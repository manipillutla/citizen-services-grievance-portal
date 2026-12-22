import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { jsonResponse, problemResponse } from '../test/utils'
import { ApiError } from './errors'
import { apiFetch, refreshAccessToken, setSessionExpiredHandler } from './http'
import { getAccessToken, setAccessToken } from './tokenStore'

const token = (value: string) => jsonResponse({ accessToken: value, tokenType: 'Bearer', expiresInSeconds: 900 })

beforeEach(() => {
  setAccessToken(null)
  setSessionExpiredHandler(null)
})
afterEach(() => vi.unstubAllGlobals())

describe('apiFetch', () => {
  it('sends the bearer token and returns the parsed body', async () => {
    setAccessToken('abc')
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ ok: true }))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiFetch<{ ok: boolean }>('/api/v1/me')).resolves.toEqual({ ok: true })
    const headers = fetchMock.mock.calls[0][1].headers as Record<string, string>
    expect(headers.Authorization).toBe('Bearer abc')
  })

  it('renews the access token once after a 401 and retries the request', async () => {
    setAccessToken('expired')
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(problemResponse(401, 'UNAUTHENTICATED', 'Sign in'))
      .mockResolvedValueOnce(token('fresh'))
      .mockResolvedValueOnce(jsonResponse({ id: 1 }))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiFetch('/api/v1/me')).resolves.toEqual({ id: 1 })
    expect(fetchMock.mock.calls[1][0]).toBe('/api/v1/auth/refresh')
    const retryHeaders = fetchMock.mock.calls[2][1].headers as Record<string, string>
    expect(retryHeaders.Authorization).toBe('Bearer fresh')
    expect(getAccessToken()).toBe('fresh')
  })

  it('reports an expired session when the refresh fails', async () => {
    setAccessToken('expired')
    const expired = vi.fn()
    setSessionExpiredHandler(expired)
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValueOnce(problemResponse(401, 'UNAUTHENTICATED', 'Sign in'))
        .mockResolvedValueOnce(problemResponse(401, 'INVALID_REFRESH_TOKEN', 'Session ended')),
    )

    await expect(apiFetch('/api/v1/me')).rejects.toBeInstanceOf(ApiError)
    expect(expired).toHaveBeenCalledOnce()
    expect(getAccessToken()).toBeNull()
  })

  it('does not try to refresh for requests made without authentication', async () => {
    const fetchMock = vi.fn().mockResolvedValue(problemResponse(401, 'INVALID_CREDENTIALS', 'Wrong'))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiFetch('/api/v1/auth/login', { method: 'POST', body: {}, auth: false })).rejects.toMatchObject({
      status: 401,
      code: 'INVALID_CREDENTIALS',
    })
    expect(fetchMock).toHaveBeenCalledOnce()
  })

  it('turns problem+json field errors into an ApiError', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        problemResponse(400, 'VALIDATION_ERROR', 'Invalid', {
          traceId: 't-1',
          fieldErrors: [{ field: 'email', code: 'INVALID_FORMAT', message: 'Bad email' }],
        }),
      ),
    )
    const error = (await apiFetch('/x', { auth: false }).catch((e: unknown) => e)) as ApiError
    expect(error.fieldErrors).toEqual([{ field: 'email', code: 'INVALID_FORMAT', message: 'Bad email' }])
    expect(error.traceId).toBe('t-1')
  })

  it('maps a network failure to a friendly error with status 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    await expect(apiFetch('/x', { auth: false })).rejects.toMatchObject({ status: 0, code: 'NETWORK_ERROR' })
  })
})

describe('refreshAccessToken', () => {
  it('shares one request between concurrent callers (refresh tokens rotate)', async () => {
    const fetchMock = vi.fn().mockResolvedValue(token('shared'))
    vi.stubGlobal('fetch', fetchMock)

    const [a, b] = await Promise.all([refreshAccessToken(), refreshAccessToken()])
    expect(a).toBe('shared')
    expect(b).toBe('shared')
    expect(fetchMock).toHaveBeenCalledOnce()
    const headers = fetchMock.mock.calls[0][1].headers as Record<string, string>
    expect(headers['X-Requested-With']).toBe('XMLHttpRequest')
  })
})
