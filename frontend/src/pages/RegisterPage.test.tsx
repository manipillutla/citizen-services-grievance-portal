import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { fakeAuth, jsonResponse, problemResponse, renderPage } from '../test/utils'
import RegisterPage from './RegisterPage'

afterEach(() => vi.unstubAllGlobals())

async function fillForm(overrides: Partial<Record<'name' | 'email' | 'password' | 'confirm', string>> = {}) {
  const v = { name: 'Demo Citizen', email: 'new@demo.example', password: 'Correct-Horse-9-Battery', confirm: 'Correct-Horse-9-Battery', ...overrides }
  await userEvent.type(screen.getByLabelText('Full name'), v.name)
  await userEvent.type(screen.getByLabelText('Email address'), v.email)
  await userEvent.type(screen.getByLabelText('Password'), v.password)
  await userEvent.type(screen.getByLabelText('Confirm password'), v.confirm)
  await userEvent.click(screen.getByLabelText('I accept the Terms and Privacy notice'))
}

describe('RegisterPage', () => {
  it('checks the fields before calling the server', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)
    renderPage(<RegisterPage />, fakeAuth(), '/register')

    await fillForm({ password: 'short', confirm: 'different' })
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

    expect(screen.getByText('Use at least 10 characters.')).toBeInTheDocument()
    expect(screen.getByText('The passwords do not match.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('links the terms and the privacy notice from the checkbox label', () => {
    renderPage(<RegisterPage />, fakeAuth(), '/register')
    expect(screen.getByRole('link', { name: 'Terms' })).toHaveAttribute('href', '/terms')
    expect(screen.getByRole('link', { name: 'Privacy notice' })).toHaveAttribute('href', '/privacy')
  })

  it('asks the user to accept the terms', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)
    renderPage(<RegisterPage />, fakeAuth(), '/register')

    await userEvent.type(screen.getByLabelText('Full name'), 'Demo Citizen')
    await userEvent.type(screen.getByLabelText('Email address'), 'new@demo.example')
    await userEvent.type(screen.getByLabelText('Password'), 'Correct-Horse-9-Battery')
    await userEvent.type(screen.getByLabelText('Confirm password'), 'Correct-Horse-9-Battery')
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

    expect(screen.getByText('Please accept the terms to continue.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('sends the details, then moves to sign-in with a confirmation', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ id: 'u1', email: 'new@demo.example' }, 201))
    vi.stubGlobal('fetch', fetchMock)
    renderPage(<RegisterPage />, fakeAuth(), '/register')

    await fillForm()
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

    await waitFor(() => expect(fetchMock).toHaveBeenCalledOnce())
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(url).toBe('/api/v1/auth/register')
    expect(JSON.parse(init.body as string)).toEqual({
      email: 'new@demo.example',
      password: 'Correct-Horse-9-Battery',
      displayName: 'Demo Citizen',
    })
    expect(await screen.findByTestId('elsewhere')).toBeInTheDocument()
  })

  it('shows a server-side password problem next to the password field', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        problemResponse(400, 'VALIDATION_ERROR', 'Invalid', {
          fieldErrors: [{ field: 'password', code: 'COMMON_PASSWORD', message: 'This password is too common.' }],
        }),
      ),
    )
    renderPage(<RegisterPage />, fakeAuth(), '/register')

    await fillForm({ password: 'Password1234567', confirm: 'Password1234567' })
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

    expect(await screen.findByText('This password is too common.')).toBeInTheDocument()
    expect(screen.getByLabelText('Password')).toHaveAttribute('aria-invalid', 'true')
  })

  it('tells the user when the email is already registered', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        problemResponse(409, 'EMAIL_ALREADY_REGISTERED', 'An account with this email address already exists.'),
      ),
    )
    renderPage(<RegisterPage />, fakeAuth(), '/register')

    await fillForm()
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

    expect(await screen.findByText('An account with this email address already exists.')).toBeInTheDocument()
  })
})
