import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { fetchMe, loginRequest, logoutRequest, type AuthUser } from '../api/auth'
import { primaryRole, type RoleKey } from '../layout/navConfig'
import { refreshAccessToken, setSessionExpiredHandler } from '../api/http'

export type AuthStatus = 'loading' | 'authenticated' | 'anonymous'

export interface AuthContextValue {
  status: AuthStatus
  user: AuthUser | null
  login: (email: string, password: string) => Promise<void>
  logout: () => Promise<void>
  workspace?: RoleKey
  selectWorkspace?: (role: RoleKey) => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)

interface AuthState {
  status: AuthStatus
  user: AuthUser | null
}

const ANONYMOUS: AuthState = { status: 'anonymous', user: null }

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>({ status: 'loading', user: null })
  const [selected,setSelected]=useState<RoleKey|null>(null)
  const workspace=selected&&state.user?.roles.includes(selected)?selected:primaryRole(state.user?.roles??[])
  const selectWorkspace=useCallback((role:RoleKey)=>{if(state.user?.roles.includes(role))setSelected(role)},[state.user])

  // Restore the session after a page load using the HttpOnly refresh cookie.
  useEffect(() => {
    let cancelled = false
    setSessionExpiredHandler(() => setState(ANONYMOUS))
    void (async () => {
      const token = await refreshAccessToken()
      if (!token) {
        if (!cancelled) setState(ANONYMOUS)
        return
      }
      try {
        const user = await fetchMe()
        if (!cancelled) setState({ status: 'authenticated', user })
      } catch {
        if (!cancelled) setState(ANONYMOUS)
      }
    })()
    return () => {
      cancelled = true
      setSessionExpiredHandler(null)
    }
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    setSelected(null)
    await loginRequest(email, password)
    const user = await fetchMe()
    setState({ status: 'authenticated', user })
  }, [])

  const logout = useCallback(async () => {
    try {
      await logoutRequest()
    } finally {
      setSelected(null)
      setState(ANONYMOUS)
    }
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({ status: state.status, user: state.user, login, logout, workspace, selectWorkspace }),
    [state, login, logout, workspace, selectWorkspace],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used inside an AuthProvider')
  }
  return context
}
