import { render } from '@testing-library/react'
import type { ReactElement } from 'react'
import { vi } from 'vitest'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext, type AuthContextValue } from '../auth/AuthContext'

export function fakeAuth(overrides: Partial<AuthContextValue> = {}): AuthContextValue {
  return {
    status: 'anonymous',
    user: null,
    login: async () => {},
    logout: async () => {},
    ...overrides,
  }
}

/** Renders a page inside a router and a fake auth context, with a catch-all route that shows its path. */
export function renderPage(ui: ReactElement, auth: AuthContextValue, path = '/') {
  return render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path={path.split('?')[0]} element={ui} />
          <Route path="*" element={<p data-testid="elsewhere">navigated</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

export function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

export function problemResponse(status: number, code: string, detail: string, extra: object = {}): Response {
  return new Response(JSON.stringify({ status, code, detail, title: detail, ...extra }), {
    status,
    headers: { 'Content-Type': 'application/problem+json' },
  })
}

type RouteHandler = (url: string, init: RequestInit) => Response | Promise<Response>

/**
 * Replaces fetch with a table of handlers keyed by "METHOD /path". An unlisted request fails the test, so a
 * page cannot quietly call an endpoint the test did not expect.
 */
export function mockApi(routes: Record<string, RouteHandler>) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const url = String(input)
    const key = `${init.method ?? 'GET'} ${url}`
    const handler = routes[key]
    if (!handler) throw new Error(`Unexpected request: ${key}`)
    return handler(url, init)
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

export function bodyOf(fetchMock: ReturnType<typeof mockApi>, key: string): unknown {
  const call = fetchMock.mock.calls.find(([input, init]) => `${init?.method ?? 'GET'} ${String(input)}` === key)
  if (!call) throw new Error(`No request was made: ${key}`)
  return JSON.parse(String(call[1]?.body))
}
