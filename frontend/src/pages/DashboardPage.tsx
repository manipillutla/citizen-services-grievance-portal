import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchSystemInfo, type SystemInfo } from '../api/systemInfo'
import { useAuth } from '../auth/AuthContext'
import PageHeader from '../components/PageHeader'
import { primaryRole, ROLE_LABEL } from '../layout/navConfig'

type ApiState =
  | { status: 'loading' }
  | { status: 'online'; info: SystemInfo }
  | { status: 'offline'; message: string }

/**
 * Landing page after login for every role. The designed dashboards (CIT-001, OFF-001, MGR-001, ADM-001) need
 * complaint data and reports that are built in later slices, so this page shows the account and what is available now.
 */
export default function DashboardPage() {
  const { user } = useAuth()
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

  if (!user) return null
  const role = primaryRole(user.roles)
  const firstName = (user.displayName ?? user.email).split(/[\s@]/)[0]

  return (
    <>
      <PageHeader eyebrow={`${ROLE_LABEL[role]} workspace`} title={`Welcome, ${firstName}`}
        subtitle="Portfolio/demo project. Synthetic data only. Not an official government application." />

      <div className="row">
        <section className="card" aria-labelledby="account-heading">
          <h2 className="section" id="account-heading" style={{ marginTop: 0 }}>Your account</h2>
          <div className="kv"><span>Name</span><b>{user.displayName ?? 'Not set'}</b></div>
          <div className="kv"><span>Email</span><b>{user.email}</b></div>
          <div className="kv"><span>Role</span><b>{user.roles.map((r) => ROLE_LABEL[r as keyof typeof ROLE_LABEL] ?? r).join(', ')}</b></div>
          {user.department && <div className="kv"><span>Department</span><b>{user.department.name}</b></div>}
        </section>

        <section className="card" aria-labelledby="available-heading">
          <h2 className="section" id="available-heading" style={{ marginTop: 0 }}>Available now</h2>
          {role === 'SUPER_ADMIN' ? (
            <>
              <p className="muted">Manage the complaint catalogue and organisation.</p>
              <div className="form-actions">
                <Link className="btn" to="/admin/departments">Departments</Link>
                <Link className="btn2" to="/admin/catalogue">Categories &amp; routing</Link>
              </div>
            </>
          ) : (
            <p className="muted">Complaint features for your role are being built slice by slice. Items marked “Soon” in the menu are designed but not available yet.</p>
          )}
        </section>

        <section className="card" aria-labelledby="api-status-heading">
          <h2 className="section" id="api-status-heading" style={{ marginTop: 0 }}>Backend status</h2>
          {api.status === 'loading' && <p role="status">Checking the backend…</p>}
          {api.status === 'online' && <p role="status" data-testid="api-online">Backend online: {api.info.name} v{api.info.version}</p>}
          {api.status === 'offline' && (
            <p role="alert" data-testid="api-offline">Backend not reachable ({api.message}). Start the Spring Boot application on port 8080.</p>
          )}
        </section>
      </div>
    </>
  )
}
