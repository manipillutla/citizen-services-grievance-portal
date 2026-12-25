import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { setAccessToken } from './api/tokenStore'
import App from './App'
import { AuthProvider } from './auth/AuthContext'
import { jsonResponse, problemResponse } from './test/utils'

const ME = {
  id: 'u1',
  email: 'citizen1@demo.example',
  displayName: 'Demo Citizen One',
  phone: null,
  roles: ['CITIZEN'],
  department: null,
}

function renderApp(path = '/') {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  )
}

beforeEach(() => setAccessToken(null))
afterEach(() => vi.unstubAllGlobals())

describe('App', () => {
  it('shows the public home page to a visitor without a session', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(problemResponse(401, 'INVALID_REFRESH_TOKEN', 'No session')))
    renderApp()
    expect(await screen.findByRole('heading', { name: /Report local issues/ })).toBeInTheDocument()
    expect(screen.getAllByRole('link', { name: 'Log in' }).length).toBeGreaterThan(0)
  })

  it('sends a visitor who opens a protected page to the login page', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(problemResponse(401, 'INVALID_REFRESH_TOKEN', 'No session')))
    renderApp('/admin/departments')
    expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })

  it('restores an existing session from the refresh cookie', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url: string) => {
        if (url === '/api/v1/auth/refresh') return jsonResponse({ accessToken: 't1', tokenType: 'Bearer', expiresInSeconds: 900 })
        if (url === '/api/v1/me') return jsonResponse(ME)
        if (url === '/api/v1/dashboard?view=CITIZEN') return jsonResponse({ statusCounts: {}, recent: [], workload: [] })
        return jsonResponse({ name: 'Portal', version: '0.1.0', profiles: [], notice: '', serverTime: '' })
      }),
    )
    renderApp()
    expect(await screen.findByRole('heading', { name: 'Welcome, Demo' })).toBeInTheDocument()
    expect(screen.getByText('Demo Citizen One')).toBeInTheDocument()
    expect(screen.getAllByText('Citizen').length).toBeGreaterThan(0)
  })

  it('signs in, shows the home page and signs out again', async () => {
    const fetchMock = vi.fn(async (url: string, init?: RequestInit) => {
      if (url === '/api/v1/auth/refresh') return problemResponse(401, 'INVALID_REFRESH_TOKEN', 'No session')
      if (url === '/api/v1/auth/login') {
        expect(JSON.parse(init!.body as string)).toEqual({ email: 'citizen1@demo.example', password: 'DemoPass#2026' })
        return jsonResponse({ accessToken: 't2', tokenType: 'Bearer', expiresInSeconds: 900 })
      }
      if (url === '/api/v1/me') return jsonResponse(ME)
        if (url === '/api/v1/dashboard?view=CITIZEN') return jsonResponse({ statusCounts: {}, recent: [], workload: [] })
      if (url === '/api/v1/auth/logout') return new Response(null, { status: 204 })
      return jsonResponse({ name: 'Portal', version: '0.1.0', profiles: [], notice: '', serverTime: '' })
    })
    vi.stubGlobal('fetch', fetchMock)
    renderApp('/login')

    await userEvent.type(await screen.findByLabelText('Email address'), 'citizen1@demo.example')
    await userEvent.type(screen.getByLabelText('Password'), 'DemoPass#2026')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('heading', { name: 'Welcome, Demo' })).toBeInTheDocument()
    expect(screen.getAllByText('Demo Citizen One').length).toBeGreaterThan(0)

    await userEvent.click(screen.getByRole('button', { name: /Sign out/ }))
    expect(await screen.findByRole('heading', { name: 'You’ve signed out' })).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/logout', expect.objectContaining({ method: 'POST' }))
  })

  it.each([
    ['CITIZEN', '/complaints', 'My complaints', '/api/v1/complaints/mine?page=0&size=20', '/admin/staff'],
    ['OFFICER', '/officer/complaints', 'My assigned complaints', '/api/v1/work-queue/mine?page=0&size=20', '/manager/complaints'],
    ['MANAGER', '/manager/complaints', 'Department complaint register', '/api/v1/departments/d1/queue?page=0&size=20', '/officer/complaints'],
    ['SUPER_ADMIN', '/admin/staff', 'Staff accounts', '/api/v1/admin/staff?page=0&size=20', '/complaints'],
  ])('keeps %s workspace routes connected after merging the public site', async (role, path, _heading, endpoint, deniedPath) => {
    const fetch = vi.fn(async (url: string) => {
      if (url === '/api/v1/auth/refresh') return jsonResponse({ accessToken: 't-role', tokenType: 'Bearer', expiresInSeconds: 900 })
      if (url === '/api/v1/me') return jsonResponse({ ...ME, roles: [role], department: role === 'OFFICER' || role === 'MANAGER' ? { id: 'd1', name: 'Roads', code: 'ROADS' } : null })
      if (url === '/api/v1/catalogue/categories') return jsonResponse([])
      if (url === endpoint) return jsonResponse({ items: [], page: 0, size: 20, hasNext: false })
      throw new Error('Unexpected request: ' + url)
    })
    vi.stubGlobal('fetch', fetch)
    const app = renderApp(path)
    await screen.findByText(role === 'SUPER_ADMIN' ? 'No staff accounts found.' : 'No complaints found')
    expect(fetch).toHaveBeenCalledWith(endpoint, expect.anything())
    app.unmount()
    setAccessToken(null)
    renderApp(deniedPath)
    expect(await screen.findByRole('heading', { name: 'Access denied' })).toBeInTheDocument()
  })

})
