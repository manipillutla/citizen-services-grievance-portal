import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { setAccessToken } from './api/tokenStore'
import App from './App'
import { AuthProvider } from './auth/AuthContext'
import { jsonResponse, mockApi, problemResponse } from './test/utils'

const sub = (id: string, name: string) => ({
  id, code: id.toUpperCase(), name, description: null, formGuidance: null, emergencyGuidanceRequired: false,
  askSafetyRisk: false, askMultipleLocations: false, askFacilityOutage: false,
})
const CATEGORIES = [
  { id: 'c1', code: 'LIGHT', name: 'Public street lighting', description: null, subcategories: [sub('s1', 'Streetlight not working'), sub('s2', 'Damaged pole')] },
  { id: 'c2', code: 'ROAD', name: 'Roads and transportation', description: null, subcategories: [sub('s3', 'Pothole')] },
]

function renderSite(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider><App /></AuthProvider>
    </MemoryRouter>,
  )
}

function visitorApi(extra: Parameters<typeof mockApi>[0] = {}) {
  return mockApi({
    'POST /api/v1/auth/refresh': () => problemResponse(401, 'INVALID_REFRESH_TOKEN', 'No session'),
    'GET /api/v1/public/catalogue/categories': () => jsonResponse(CATEGORIES),
    ...extra,
  })
}

beforeEach(() => setAccessToken(null))
afterEach(() => vi.unstubAllGlobals())

describe('Public website (before login)', () => {
  it('shows the landing page with the calls to action and the live categories', async () => {
    visitorApi()
    renderSite('/')

    expect(await screen.findByRole('heading', { level: 1, name: /Report local issues/ })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Submit a complaint/ })).toHaveAttribute('href', '/login')
    expect(screen.getByRole('link', { name: 'Log in to track' })).toHaveAttribute('href', '/login')
    const services = await screen.findByText('Public street lighting')
    expect(services).toBeInTheDocument()
    expect(screen.getByText(/Streetlight not working · Damaged pole/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /View service directory/ })).toHaveAttribute('href', '/services')
    expect(screen.getAllByText(/Independent demonstration project/i).length).toBeGreaterThan(0)
  })

  it('shows the navigation tabs and marks the current page', async () => {
    visitorApi()
    renderSite('/faq')
    const nav = await screen.findByRole('navigation', { name: 'Public site' })
    const links = within(nav).getAllByRole('link')
    expect(links.map((l) => l.textContent)).toEqual(['Service directory', 'How it works', 'FAQ', 'About', 'Help & support'])
    expect(links.map((l) => l.getAttribute('href'))).toEqual(['/services', '/how-it-works', '/faq', '/about', '/contact'])
    expect(within(nav).getByRole('link', { name: 'FAQ' })).toHaveAttribute('aria-current', 'page')
    expect(within(nav).getByRole('link', { name: 'About' })).not.toHaveAttribute('aria-current')
  })

  it.each([
    ['/about', 'About CivicConnect'],
    ['/services', 'Service directory'],
    ['/categories', 'Service directory'],
    ['/how-it-works', 'How a complaint is handled'],
    ['/contact', 'Help & support'],
    ['/faq', 'Frequently asked questions'],
    ['/privacy', 'Privacy and demo data'],
    ['/terms', 'Terms of use'],
  ])('opens %s', async (path, heading) => {
    visitorApi()
    renderSite(path)
    expect(await screen.findByRole('heading', { level: 1, name: heading })).toBeInTheDocument()
    expect(document.title).toBe(`${heading} · CivicConnect`)
    expect(within(screen.getAllByRole('banner')[0]).getByRole('link', { name: 'Register' })).toHaveAttribute('href', '/register')
    expect(screen.getByRole('navigation', { name: 'Footer' })).toBeInTheDocument()
  })

  it('lists every subcategory on the categories page', async () => {
    visitorApi()
    renderSite('/categories')
    const card = (await screen.findByRole('heading', { name: 'Public street lighting' })).closest('section') as HTMLElement
    expect(within(card).getByText('Streetlight not working')).toBeInTheDocument()
    expect(within(card).getByText('Damaged pole')).toBeInTheDocument()
  })

  it('explains the problem and offers a retry when the categories cannot be loaded', async () => {
    let attempt = 0
    visitorApi({
      'GET /api/v1/public/catalogue/categories': () => (++attempt === 1 ? problemResponse(500, 'INTERNAL_ERROR', 'Something went wrong.') : jsonResponse(CATEGORIES)),
    })
    renderSite('/services')
    expect(await screen.findByRole('alert')).toHaveTextContent('We couldn’t load the list of categories')
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
    expect(await screen.findByText('Roads and transportation')).toBeInTheDocument()
  })

  it('lets the visitor open an FAQ answer', async () => {
    visitorApi()
    renderSite('/faq')
    const summary = await screen.findByText('Do I need an account?')
    const details = summary.closest('details') as HTMLDetailsElement
    expect(details.open).toBe(false)
    await userEvent.click(summary)
    await waitFor(() => expect(details.open).toBe(true))
  })

  it('keeps the signed-in workspace on information pages', async () => {
    visitorApi({
      'POST /api/v1/auth/refresh': () => jsonResponse({ accessToken: 't', tokenType: 'Bearer', expiresInSeconds: 900 }),
      'GET /api/v1/me': () => jsonResponse({ id: 'u1', email: 'c@demo.example', displayName: 'Demo Citizen', phone: null, roles: ['CITIZEN'], department: null }),
    })
    renderSite('/about')
    expect(await screen.findByRole('link', { name: 'Dashboard' })).toHaveAttribute('href', '/')
    expect(screen.queryByRole('link', { name: 'Log in' })).not.toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Register' })).not.toBeInTheDocument()
  })

  it('sends unknown addresses to the home page', async () => {
    visitorApi()
    renderSite('/no-such-page')
    expect(await screen.findByRole('heading', { level: 1, name: /Report local issues/ })).toBeInTheDocument()
  })

  it('links the terms and privacy pages from the registration form', async () => {
    visitorApi()
    renderSite('/register')
    const label = (await screen.findByLabelText(/I accept the/)).closest('label') as HTMLElement
    expect(within(label).getByRole('link', { name: 'Terms' })).toHaveAttribute('href', '/terms')
    expect(within(label).getByRole('link', { name: 'Privacy notice' })).toHaveAttribute('href', '/privacy')
  })
})
