/**
 * The access token lives only in this module's memory (SRS FD-17). It is never written to localStorage or
 * sessionStorage, so a page reload drops it and the session is restored through the HttpOnly refresh cookie.
 */
let accessToken: string | null = null

export function getAccessToken(): string | null {
  return accessToken
}

export function setAccessToken(token: string | null): void {
  accessToken = token
}
