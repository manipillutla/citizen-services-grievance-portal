import { Link, Outlet } from 'react-router-dom'
import { useAuth } from './AuthContext'

/**
 * Shows the nested routes only to users who hold one of the roles; everyone else sees the "Access denied" frame
 * (design AUTH-007). This only improves the screen: the server independently refuses every request the role may not make.
 */
export default function RoleRoute({ roles }: { roles: string[] }) {
  const { user } = useAuth()
  const allowed = user?.roles.some((role) => roles.includes(role)) ?? false
  if (!allowed) {
    return (
      <section className="card denied" aria-labelledby="denied-heading">
        <div className="big" aria-hidden="true">⛔</div>
        <h1 className="h1" id="denied-heading">Access denied</h1>
        <p role="alert" className="muted">Your account does not have permission to open this page. If you think this is a mistake, contact your administrator.</p>
        <div className="form-actions" style={{ justifyContent: 'center' }}>
          <Link className="btn" to="/">Back to my workspace</Link>
        </div>
      </section>
    )
  }
  return <Outlet />
}
