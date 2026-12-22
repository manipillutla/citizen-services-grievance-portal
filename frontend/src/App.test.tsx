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

function renderApp() {
  return render(
    <MemoryRouter initialEntries={['/']}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  )
}

beforeEach(() => setAccessToken(null))
afterEach(() => vi.unstubAllGlobals())

describe('App', () => {
  it('shows the sign-in page to a visitor without a session', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(problemResponse(401, 'INVALID_REFRESH_TOKEN', 'No session')))
    renderApp()
    expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })

  it('restores an existing session from the refresh cookie', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url: string) => {
        if (url === '/api/v1/auth/refresh') return jsonResponse({ accessToken: 't1', tokenType: 'Bearer', expiresInSeconds: 900 })
        if (url === '/api/v1/me') return jsonResponse(ME)
        return jsonResponse({ name: 'Portal', version: '0.1.0', profiles: [], notice: '', serverTime: '' })
      }),
    )
    renderApp()
    expect(await screen.findByRole('heading', { name: 'Welcome, Demo' })).toBeInTheDocument()
    expect(screen.getByText('citizen1@demo.example')).toBeInTheDocument()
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
      if (url === '/api/v1/auth/logout') return new Response(null, { status: 204 })
      return jsonResponse({ name: 'Portal', version: '0.1.0', profiles: [], notice: '', serverTime: '' })
    })
    vi.stubGlobal('fetch', fetchMock)
    renderApp()

    await userEvent.type(await screen.findByLabelText('Email address'), 'citizen1@demo.example')
    await userEvent.type(screen.getByLabelText('Password'), 'DemoPass#2026')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('heading', { name: 'Welcome, Demo' })).toBeInTheDocument()
    expect(screen.getAllByText('Demo Citizen One').length).toBeGreaterThan(0)

    await userEvent.click(screen.getByRole('button', { name: /Sign out/ }))
    expect(await screen.findByRole('heading', { name: 'You’ve signed out' })).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/logout', expect.objectContaining({ method: 'POST' }))
  })
})
