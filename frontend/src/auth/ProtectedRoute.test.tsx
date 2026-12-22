import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import { fakeAuth } from '../test/utils'
import { AuthContext, type AuthContextValue } from './AuthContext'
import ProtectedRoute from './ProtectedRoute'

function renderAt(auth: AuthContextValue) {
  return render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={['/private']}>
        <Routes>
          <Route path="/login" element={<p>login page</p>} />
          <Route element={<ProtectedRoute />}>
            <Route path="/private" element={<p>secret</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('ProtectedRoute', () => {
  it('sends anonymous visitors to the sign-in page', () => {
    renderAt(fakeAuth({ status: 'anonymous' }))
    expect(screen.getByText('login page')).toBeInTheDocument()
    expect(screen.queryByText('secret')).not.toBeInTheDocument()
  })

  it('waits while the session is being restored', () => {
    renderAt(fakeAuth({ status: 'loading' }))
    expect(screen.getByRole('status')).toHaveTextContent('Loading your session')
    expect(screen.queryByText('secret')).not.toBeInTheDocument()
  })

  it('shows the page to signed-in users', () => {
    renderAt(fakeAuth({ status: 'authenticated' }))
    expect(screen.getByText('secret')).toBeInTheDocument()
  })
})
