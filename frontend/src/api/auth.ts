import { apiFetch, type TokenResponse } from './http'
import { setAccessToken } from './tokenStore'

export interface DepartmentRef {
  id: string
  code: string
  name: string
}

export interface AuthUser {
  id: string
  email: string
  displayName: string | null
  phone: string | null
  roles: string[]
  department: DepartmentRef | null
}

export interface RegisterInput {
  email: string
  password: string
  displayName: string
  phone?: string
}

export async function loginRequest(email: string, password: string): Promise<void> {
  const token = await apiFetch<TokenResponse>('/api/v1/auth/login', {
    method: 'POST',
    body: { email, password },
    auth: false,
  })
  setAccessToken(token.accessToken)
}

export function registerRequest(input: RegisterInput): Promise<AuthUser> {
  return apiFetch<AuthUser>('/api/v1/auth/register', { method: 'POST', body: input, auth: false })
}

export function fetchMe(): Promise<AuthUser> {
  return apiFetch<AuthUser>('/api/v1/me')
}

export async function logoutRequest(): Promise<void> {
  try {
    await apiFetch<void>('/api/v1/auth/logout', {
      method: 'POST',
      auth: false,
      headers: { 'X-Requested-With': 'XMLHttpRequest' },
    })
  } finally {
    setAccessToken(null)
  }
}
