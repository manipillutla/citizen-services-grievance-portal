import { ApiError, errorFromResponse, networkError } from './errors'
import { getAccessToken, setAccessToken } from './tokenStore'

export interface TokenResponse {
  accessToken: string
  tokenType: string
  expiresInSeconds: number
}

const CSRF_HEADERS = { 'X-Requested-With': 'XMLHttpRequest' }

let inflightRefresh: Promise<string | null> | null = null
let sessionExpiredHandler: (() => void) | null = null

/** Called when a signed-in session can no longer be renewed (the provider then shows the sign-in page). */
export function setSessionExpiredHandler(handler: (() => void) | null): void {
  sessionExpiredHandler = handler
}

/**
 * Exchanges the HttpOnly refresh cookie for a new access token. Calls made while a refresh is already running
 * share the same request: the server rotates the refresh token, so a second concurrent call with the old
 * cookie would be treated as token reuse and end the session.
 */
export function refreshAccessToken(): Promise<string | null> {
  if (!inflightRefresh) {
    inflightRefresh = doRefresh().finally(() => {
      inflightRefresh = null
    })
  }
  return inflightRefresh
}

async function doRefresh(): Promise<string | null> {
  try {
    const response = await fetch('/api/v1/auth/refresh', {
      method: 'POST',
      headers: { Accept: 'application/json', ...CSRF_HEADERS },
    })
    if (!response.ok) {
      setAccessToken(null)
      return null
    }
    const body = (await response.json()) as TokenResponse
    setAccessToken(body.accessToken)
    return body.accessToken
  } catch {
    setAccessToken(null)
    return null
  }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE'
  body?: unknown
  /** Send the access token and renew it once on a 401. Defaults to true. */
  auth?: boolean
  headers?: Record<string, string>
  signal?: AbortSignal
}

async function send(path: string, options: RequestOptions, token: string | null): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json', ...options.headers }
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }
  try {
    return await fetch(path, {
      method: options.method ?? 'GET',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      signal: options.signal,
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw error
    }
    throw networkError()
  }
}

export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const useAuth = options.auth ?? true
  let response = await send(path, options, useAuth ? getAccessToken() : null)

  if (useAuth && response.status === 401) {
    const renewed = await refreshAccessToken()
    if (renewed) {
      response = await send(path, options, renewed)
    } else {
      sessionExpiredHandler?.()
    }
  }

  if (!response.ok) {
    throw await errorFromResponse(response)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

export { ApiError }
