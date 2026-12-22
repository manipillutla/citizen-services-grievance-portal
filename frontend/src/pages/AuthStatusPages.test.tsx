import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import RegisterSuccessPage from './RegisterSuccessPage'
import SignedOutPage from './SignedOutPage'

describe('RegisterSuccessPage (AUTH-002)', () => {
  it('confirms the new account and links to log in', () => {
    render(
      <MemoryRouter initialEntries={[{ pathname: '/register/success', state: { name: 'Demo Citizen', email: 'new@demo.example' } }]}>
        <RegisterSuccessPage />
      </MemoryRouter>,
    )
    expect(screen.getByRole('heading', { name: 'Account created' })).toBeInTheDocument()
    expect(screen.getByText('new@demo.example')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Continue to log in' })).toHaveAttribute('href', '/login')
  })

  it('still works when opened directly', () => {
    render(<MemoryRouter><RegisterSuccessPage /></MemoryRouter>)
    expect(screen.getByRole('heading', { name: 'Account created' })).toBeInTheDocument()
  })
})

describe('SignedOutPage (AUTH-009)', () => {
  it('confirms the sign-out and offers to log in again', () => {
    render(<MemoryRouter><SignedOutPage /></MemoryRouter>)
    expect(screen.getByRole('heading', { name: 'You’ve signed out' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Log in again' })).toHaveAttribute('href', '/login')
  })
})
