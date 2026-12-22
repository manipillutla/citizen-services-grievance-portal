import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '../api/errors'
import { fakeAuth, renderPage } from '../test/utils'
import LoginPage from './LoginPage'

describe('LoginPage', () => {
  it('asks for the missing fields and does not call the server', async () => {
    const login = vi.fn()
    renderPage(<LoginPage />, fakeAuth({ login }), '/login')

    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(screen.getByText('Please enter your email address.')).toBeInTheDocument()
    expect(login).not.toHaveBeenCalled()
    expect(screen.getByLabelText('Email address')).toHaveFocus()
    expect(screen.getByLabelText('Email address')).toHaveAttribute('aria-invalid', 'true')
  })

  it('signs in with the trimmed email and then leaves the page', async () => {
    const login = vi.fn().mockResolvedValue(undefined)
    renderPage(<LoginPage />, fakeAuth({ login }), '/login')

    await userEvent.type(screen.getByLabelText('Email address'), '  citizen1@demo.example ')
    await userEvent.type(screen.getByLabelText('Password'), 'DemoPass#2026')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    await waitFor(() => expect(login).toHaveBeenCalledWith('citizen1@demo.example', 'DemoPass#2026'))
    expect(await screen.findByTestId('elsewhere')).toBeInTheDocument()
  })

  it('shows one generic message for wrong credentials and clears the password', async () => {
    const login = vi.fn().mockRejectedValue(new ApiError(401, 'INVALID_CREDENTIALS', 'ignored'))
    renderPage(<LoginPage />, fakeAuth({ login }), '/login')

    await userEvent.type(screen.getByLabelText('Email address'), 'a@b.example')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-password')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('We couldn’t sign you in')
    expect(screen.getByLabelText('Password')).toHaveValue('')
  })

  it('shows the server message when the account is temporarily locked', async () => {
    const login = vi
      .fn()
      .mockRejectedValue(new ApiError(429, 'TOO_MANY_ATTEMPTS', 'Too many failed sign-in attempts.'))
    renderPage(<LoginPage />, fakeAuth({ login }), '/login')

    await userEvent.type(screen.getByLabelText('Email address'), 'a@b.example')
    await userEvent.type(screen.getByLabelText('Password'), 'x')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Too many failed sign-in attempts.')
  })

  it('redirects away when the user is already signed in', () => {
    renderPage(<LoginPage />, fakeAuth({ status: 'authenticated' }), '/login')
    expect(screen.getByTestId('elsewhere')).toBeInTheDocument()
  })

  it('shows and hides the password on request', async () => {
    renderPage(<LoginPage />, fakeAuth(), '/login')
    const field = screen.getByLabelText('Password')
    expect(field).toHaveAttribute('type', 'password')
    await userEvent.click(screen.getByRole('button', { name: /Show/ }))
    expect(field).toHaveAttribute('type', 'text')
    await userEvent.click(screen.getByRole('button', { name: /Hide/ }))
    expect(field).toHaveAttribute('type', 'password')
  })

  it('links to registration', () => {
    renderPage(<LoginPage />, fakeAuth(), '/login')
    expect(screen.getByRole('link', { name: 'Create an account' })).toHaveAttribute('href', '/register')
  })
})
