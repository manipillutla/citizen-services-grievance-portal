import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { AuthUser } from '../api/auth'
import { AuthContext } from '../auth/AuthContext'
import { fakeAuth, jsonResponse, mockApi } from '../test/utils'
import DashboardPage from './DashboardPage'


function renderFor(roles: string[], department: AuthUser['department'] = null) {
  mockApi({ ['GET /api/v1/sla/monitor?view='+roles[0]+'&filter=ALL&page=0']:()=>jsonResponse({items:[],approaching:2,breached:1,escalated:0,paused:0}), ['GET /api/v1/dashboard?view=' + roles[0]]: () => jsonResponse({statusCounts: { IN_PROGRESS: 3, RESOLVED: 2 }, recent: [], workload: []}) })
  const user: AuthUser = { id: 'u', email: 'user@demo.example', displayName: 'Demo User', phone: null, roles, department }
  render(
    <AuthContext.Provider value={fakeAuth({ status: 'authenticated', user })}>
      <MemoryRouter><DashboardPage /></MemoryRouter>
    </AuthContext.Provider>,
  )
}

afterEach(() => vi.unstubAllGlobals())

describe('DashboardPage', () => {
  it('invites a citizen to submit a complaint', async () => {
    renderFor(['CITIZEN'])
    expect(screen.getByRole('heading', { name: 'Welcome, Demo' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Submit a complaint/ })).toHaveAttribute('href', '/complaints/new')
    expect(screen.queryByText('Backend status')).not.toBeInTheDocument()
    expect(await screen.findByText('All complaints')).toBeInTheDocument()
  })

  it('links a Super Admin to the administration screens', async () => {
    renderFor(['SUPER_ADMIN'])
    expect(screen.getByRole('link', { name: 'Departments' })).toHaveAttribute('href', '/admin/departments')
    expect(screen.getByRole('link', { name: /Categories & routing/ })).toHaveAttribute('href', '/admin/catalogue')
    await screen.findByText('Approaching')
  })

  it('shows the department for staff and no complaint link for officers', async () => {
    renderFor(['OFFICER'], { id: 'd', code: 'LIGHTING', name: 'Electrical / Street Lighting' })
    expect(screen.getByText('Electrical / Street Lighting')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: /Submit a complaint/ })).not.toBeInTheDocument()
    await screen.findByText('Approaching')
  })
})
