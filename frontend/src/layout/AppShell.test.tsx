import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import type { AuthUser } from '../api/auth'
import { AuthContext } from '../auth/AuthContext'
import { fakeAuth } from '../test/utils'
import AppShell from './AppShell'

function user(roles: string[], displayName = 'Test User'): AuthUser {
  return { id: 'u1', email: 'test@demo.example', displayName, phone: null, roles, department: null }
}

function renderShell(roles: string[], logout = vi.fn().mockResolvedValue(undefined), path = '/') {
  render(
    <AuthContext.Provider value={fakeAuth({ status: 'authenticated', user: user(roles), logout })}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route element={<AppShell />}>
            <Route path="/" element={<p>page content</p>} />
            <Route path="/admin/departments" element={<p>departments content</p>} />
          </Route>
          <Route path="/signed-out" element={<p>signed out page</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
  return logout
}

describe('AppShell', () => {
  it('shows the Super Admin menu with the built screens as links and the rest marked Soon', () => {
    renderShell(['SUPER_ADMIN'])
    expect(screen.getByText('Platform administration')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Departments/ })).toHaveAttribute('href', '/admin/departments')
    expect(screen.getByRole('link', { name: /Categories & routing/ })).toHaveAttribute('href', '/admin/catalogue')
    const soon = screen.getByText(/User management/).closest('span.nav')
    expect(soon).toHaveAttribute('aria-disabled', 'true')
    expect(soon).toHaveTextContent('Soon')
    expect(screen.queryByRole('link', { name: /User management/ })).not.toBeInTheDocument()
  })

  it('shows the citizen menu from the design with unbuilt items marked Soon', () => {
    renderShell(['CITIZEN'])
    expect(screen.getByText('Citizen services portal')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Overview/ })).toHaveAttribute('aria-current', 'page')
    expect(screen.getByText(/New complaint/).closest('span.nav')).toHaveAttribute('aria-disabled', 'true')
  })

  it('uses the highest role for the menu when a user holds several', () => {
    renderShell(['CITIZEN', 'OFFICER'])
    expect(screen.getByText('Officer workspace')).toBeInTheDocument()
  })

  it('shows the name, role and initials of the signed-in user', () => {
    renderShell(['MANAGER'])
    expect(screen.getByText('Test User')).toBeInTheDocument()
    expect(screen.getByText('Department Manager')).toBeInTheDocument()
    expect(screen.getByText('TU')).toBeInTheDocument()
  })

  it('shows the breadcrumb for the current page', () => {
    renderShell(['SUPER_ADMIN'], undefined, '/admin/departments')
    expect(screen.getByText('Platform administration / Administration / Departments')).toBeInTheDocument()
  })

  it('signs out and lands on the signed-out page', async () => {
    const logout = renderShell(['CITIZEN'])
    await userEvent.click(screen.getByRole('button', { name: /Sign out/ }))
    expect(await screen.findByText('signed out page')).toBeInTheDocument()
    expect(logout).toHaveBeenCalledOnce()
  })

  it('offers a skip link and a disabled notifications control', () => {
    renderShell(['CITIZEN'])
    expect(screen.getByRole('link', { name: 'Skip to content' })).toHaveAttribute('href', '#content')
    expect(screen.getByRole('button', { name: /Notifications \(not available yet\)/ })).toBeDisabled()
  })
})
