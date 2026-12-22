import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchSystemInfo, type SystemInfo } from '../api/systemInfo'
import { useAuth } from '../auth/AuthContext'

type ApiState =
  | { status: 'loading' }
  | { status: 'online'; info: SystemInfo }
  | { status: 'offline'; message: string }

const ROLE_LABELS: Record<string, string> = {
  CITIZEN: 'Citizen',
  OFFICER: 'Officer',
  MANAGER: 'Department Manager',
  SUPER_ADMIN: 'Super Admin',
}

export default function HomePage() {
  const { user, logout } = useAuth()
  const [api, setApi] = useState<ApiState>({ status: 'loading' })

  useEffect(() => {
    const controller = new AbortController()
    fetchSystemInfo(controller.signal)
      .then((info) => setApi({ status: 'online', info }))
      .catch((error: unknown) => {
        if (controller.signal.aborted) return
        setApi({ status: 'offline', message: error instanceof Error ? error.message : 'Unknown error' })
      })
    return () => controller.abort()
  }, [])

  return (
    <main className="app">
      <header className="app-header">
        <h1>Citizen Services &amp; Grievance Management Portal</h1>
        <button type="button" onClick={() => void logout()}>Sign out</button>
      </header>
      <p className="notice">Portfolio/demo project. Synthetic data only. Not an official government application.</p>

      {user?.roles.includes('SUPER_ADMIN') && (
        <nav aria-label="Main" className="tabs">
          <Link to="/admin" className="tab">Administration</Link>
        </nav>
      )}

      <section aria-labelledby="account-heading" className="card">
        <h2 id="account-heading">Your account</h2>
        <dl>
          <dt>Name</dt>
          <dd>{user?.displayName ?? 'Not set'}</dd>
          <dt>Email</dt>
          <dd>{user?.email}</dd>
          <dt>Role</dt>
          <dd>{user?.roles.map((role) => ROLE_LABELS[role] ?? role).join(', ')}</dd>
          {user?.department && (
            <>
              <dt>Department</dt>
              <dd>{user.department.name}</dd>
            </>
          )}
        </dl>
        <p className="hint">Complaint submission and tracking arrive in the next slices.</p>
      </section>

      <section aria-labelledby="api-status-heading" className="card">
        <h2 id="api-status-heading">Backend status</h2>
        {api.status === 'loading' && <p role="status">Checking the backend…</p>}
        {api.status === 'online' && (
          <p role="status" data-testid="api-online">
            Backend online: {api.info.name} v{api.info.version}
          </p>
        )}
        {api.status === 'offline' && (
          <p role="alert" data-testid="api-offline">
            Backend not reachable ({api.message}). Start the Spring Boot application on port 8080.
          </p>
        )}
      </section>
    </main>
  )
}
