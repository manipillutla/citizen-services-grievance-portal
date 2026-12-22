import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import type { AuthUser } from '../api/auth'
import { fakeAuth } from '../test/utils'
import { AuthContext } from './AuthContext'
import RoleRoute from './RoleRoute'

function user(roles: string[]): AuthUser {
  return { id: 'u', email: 'u@demo.example', displayName: 'U', phone: null, roles, department: null }
}

function renderFor(roles: string[]) {
  return render(
    <AuthContext.Provider value={fakeAuth({ status: 'authenticated', user: user(roles) })}>
      <MemoryRouter initialEntries={['/admin']}>
        <Routes>
          <Route element={<RoleRoute roles={['SUPER_ADMIN']} />}>
            <Route path="/admin" element={<p>admin area</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('RoleRoute', () => {
  it('shows the page to a user with the required role', () => {
    renderFor(['SUPER_ADMIN'])
    expect(screen.getByText('admin area')).toBeInTheDocument()
  })

  it('explains the refusal to a user without the role', () => {
    renderFor(['CITIZEN'])
    expect(screen.getByRole('alert')).toHaveTextContent('does not have permission')
    expect(screen.queryByText('admin area')).not.toBeInTheDocument()
  })
})
