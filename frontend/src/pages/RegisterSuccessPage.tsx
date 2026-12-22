import { Link, useLocation } from 'react-router-dom'
import AuthLayout from '../layout/AuthLayout'

/** Frame AUTH-002 (registration success). */
export default function RegisterSuccessPage() {
  const state = (useLocation().state ?? {}) as { name?: string; email?: string }
  return (
    <AuthLayout headline="You’re all set.">
      <div className="auth-center">
        <div className="big" style={{ color: 'var(--success)' }} aria-hidden="true">✓</div>
        <h1 className="h1">Account created</h1>
        <p className="muted">Welcome to CivicConnect. You can now log in and submit your first complaint.</p>
      </div>
      {(state.name || state.email) && (
        <div style={{ margin: '22px 0' }}>
          {state.name && <div className="kv"><span>Name</span><b>{state.name}</b></div>}
          {state.email && <div className="kv"><span>Email</span><b>{state.email}</b></div>}
          <div className="kv"><span>Account type</span><b>Citizen</b></div>
        </div>
      )}
      <Link className="btn btn-block" to="/login" state={{ notice: 'Your account has been created. Please log in.' }}>Continue to log in</Link>
    </AuthLayout>
  )
}
