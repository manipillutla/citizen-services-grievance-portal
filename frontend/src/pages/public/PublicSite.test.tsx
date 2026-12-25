import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { CatalogueCategory } from '../../api/catalogue'
import { setAccessToken } from '../../api/tokenStore'
import App from '../../App'
import { AuthProvider } from '../../auth/AuthContext'
import { jsonResponse, mockApi, problemResponse } from '../../test/utils'

const sub = (id: string, name: string) => ({
  id, code: id.toUpperCase(), name, description: null, formGuidance: null, emergencyGuidanceRequired: false,
  askSafetyRisk: false, askMultipleLocations: false, askFacilityOutage: false,
})
const CATEGORIES: CatalogueCategory[] = [
  { id: 'c1', code: 'LIGHT', name: 'Public street lighting', description: null, subcategories: [sub('s1', 'Streetlight not working'), sub('s2', 'Damaged lighting pole')] },
  { id: 'c2', code: 'ROAD', name: 'Roads and transportation', description: null, subcategories: [sub('s3', 'Pothole')] },
]

function visit(path: string, catalogue: () => Response = () => jsonResponse(CATEGORIES), extra: Parameters<typeof mockApi>[0] = {}) {
  setAccessToken(null)
  mockApi({
    'POST /api/v1/auth/refresh': () => problemResponse(401, 'INVALID_REFRESH_TOKEN', 'No session'),
    'GET /api/v1/public/catalogue/categories': catalogue,
    ...extra,
  })
  return render(<MemoryRouter initialEntries={[path]}><AuthProvider><App /></AuthProvider></MemoryRouter>)
}

afterEach(() => vi.unstubAllGlobals())

describe('public website', () => {
  it('shows the landing page with the header tabs and the live categories', async () => {
    visit('/')
    expect(await screen.findByRole('heading', { level: 1, name: /Report local issues/ })).toBeInTheDocument()

    const nav = screen.getByRole('navigation', { name: 'Public site' })
    for (const [label, href] of [['Service directory', '/services'], ['How it works', '/how-it-works'], ['FAQ', '/faq'], ['About', '/about'], ['Help & support', '/contact']]) {
      expect(within(nav).getByRole('link', { name: label })).toHaveAttribute('href', href)
    }
    expect(await screen.findByText('Public street lighting')).toBeInTheDocument()
    expect(screen.getByText(/Streetlight not working · Damaged lighting pole/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /View service directory/ })).toHaveAttribute('href', '/services')
    const header = screen.getByRole('banner')
    expect(within(header).getByRole('link', { name: 'Log in' })).toHaveAttribute('href', '/login')
    expect(within(header).getByRole('link', { name: 'Register' })).toHaveAttribute('href', '/register')
  })

  it('highlights the tab of the current page and sets the page title', async () => {
    visit('/faq')
    expect(await screen.findByRole('heading', { level: 1, name: 'Frequently asked questions' })).toBeInTheDocument()
    expect(within(screen.getByRole('navigation', { name: 'Public site' })).getByRole('link', { name: 'FAQ' })).toHaveAttribute('aria-current', 'page')
    expect(document.title).toBe('Frequently asked questions · CivicConnect')
    expect(screen.getByText('Who can see my complaint?')).toBeInTheDocument()
  })

  it('moves between tabs without a page reload', async () => {
    visit('/')
    await screen.findByRole('heading', { level: 1, name: /Report local issues/ })
    await userEvent.click(within(screen.getByRole('navigation', { name: 'Public site' })).getByRole('link', { name: 'About' }))
    expect(await screen.findByRole('heading', { level: 1, name: 'About CivicConnect' })).toBeInTheDocument()
  })

  it('lists the categories with their subcategories', async () => {
    visit('/categories')
    const section = await screen.findByRole('region', { name: 'Public street lighting' })
    expect(within(section).getAllByRole('listitem').map((li) => li.textContent)).toEqual(['Streetlight not working', 'Damaged lighting pole'])
    expect(screen.getAllByRole('link', { name: 'Register' }).length).toBeGreaterThan(0)
  })

  it('shows all subcategories in the combined service directory', async () => {
    visit('/services')
    expect(within(await screen.findByRole('region', { name: 'Roads and transportation' })).getByText('Pothole')).toBeInTheDocument()
  })

  it('shows the complaint stages on the how-it-works page', async () => {
    visit('/how-it-works')
    const stages = await screen.findByRole('list', { name: 'Complaint stages' })
    expect(within(stages).getAllByRole('listitem')).toHaveLength(6)
    expect(within(stages).getByText('Under review')).toBeInTheDocument()
  })

  it('shows the contact, about, privacy and terms pages', async () => {
    visit('/contact')
    expect(await screen.findByRole('heading',{name:'Help & support'})).toBeInTheDocument()
    expect(screen.getByRole('link',{name:'Sign in to contact support'})).toHaveAttribute('href','/login')
    expect(screen.queryByText('help@civicconnect.demo')).not.toBeInTheDocument()
  })

  it('offers privacy and terms from the footer', async () => {
    visit('/privacy')
    expect(await screen.findByRole('heading', { level: 1, name: 'Privacy and demo data' })).toBeInTheDocument()
    const footer = screen.getByRole('contentinfo')
    expect(within(footer).getByRole('link', { name: 'Terms' })).toHaveAttribute('href', '/terms')
    expect(within(footer).getByRole('link', { name: 'Privacy' })).toHaveAttribute('href', '/privacy')
  })

  it('explains a catalogue failure and lets the visitor retry', async () => {
    let attempt = 0
    visit('/categories', () => (++attempt === 1 ? problemResponse(500, 'INTERNAL_ERROR', 'Something went wrong.') : jsonResponse(CATEGORIES)))
    expect(await screen.findByRole('alert')).toHaveTextContent('couldn’t load the list of categories')
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
    expect(await screen.findByRole('region', { name: 'Roads and transportation' })).toBeInTheDocument()
  })

  it('keeps the signed-in shell on public information pages', async () => {
    visit('/about', undefined, {
      'POST /api/v1/auth/refresh': () => jsonResponse({ accessToken: 't', tokenType: 'Bearer', expiresInSeconds: 900 }),
      'GET /api/v1/me': () => jsonResponse({ id: 'u', email: 'u@demo.example', displayName: 'Demo User', phone: null, roles: ['CITIZEN'], department: null }),
    })
    const side = await screen.findByRole('complementary', { name: 'Main navigation' })
    expect(within(side).getByRole('link', { name: 'Dashboard' })).toHaveAttribute('href', '/')
    expect(screen.queryByRole('link', { name: 'Log in' })).not.toBeInTheDocument()
  })
})
