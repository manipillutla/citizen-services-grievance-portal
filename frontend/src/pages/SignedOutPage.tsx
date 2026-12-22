import { Link } from 'react-router-dom'
import AuthLayout from '../layout/AuthLayout'

/** Frame AUTH-009 (signed out). */
export default function SignedOutPage() {
  return (
    <AuthLayout headline="See you next time.">
      <div className="auth-center">
        <div className="big" style={{ color: 'var(--success)' }} aria-hidden="true">✓</div>
        <h1 className="h1">You’ve signed out</h1>
        <p className="muted">Your session on this device has ended and private information was cleared from the screen.</p>
        <div className="form-actions" style={{ justifyContent: 'center' }}>
          <Link className="btn" to="/login">Log in again</Link>
        </div>
        <p className="mini">Using the browser’s back button will not show private pages.</p>
      </div>
    </AuthLayout>
  )
}
