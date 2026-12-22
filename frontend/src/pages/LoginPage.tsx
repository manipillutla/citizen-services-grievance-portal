import { useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/errors'
import { useAuth } from '../auth/AuthContext'
import PasswordField from '../components/PasswordField'
import TextField from '../components/TextField'
import AuthLayout from '../layout/AuthLayout'

interface LocationState {
  from?: string
  notice?: string
}

interface FieldErrors {
  email?: string
  password?: string
}

function messageFor(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.code === 'INVALID_CREDENTIALS') return 'We couldn’t sign you in. Check your email and password and try again.'
    if (error.code === 'TOO_MANY_ATTEMPTS') return error.message
    if (error.status === 0) return error.message
    return error.traceId ? `${error.message} (reference ${error.traceId})` : error.message
  }
  return 'Something went wrong. Please try again.'
}

/** Frame AUTH-003 (login) with the error, locked, loading and network states from AUTH-003B. */
export default function LoginPage() {
  const { status, login } = useAuth()
  const navigate = useNavigate()
  const state = (useLocation().state ?? {}) as LocationState
  const destination = state.from && state.from.startsWith('/') ? state.from : '/'

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const emailRef = useRef<HTMLInputElement>(null)
  const passwordRef = useRef<HTMLInputElement>(null)

  if (status === 'authenticated') {
    return <Navigate to={destination} replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFormError(null)

    const errors: FieldErrors = {}
    const trimmedEmail = email.trim()
    if (!trimmedEmail) errors.email = 'Please enter your email address.'
    else if (!trimmedEmail.includes('@')) errors.email = 'Please enter a valid email address.'
    if (!password) errors.password = 'Please enter your password.'
    setFieldErrors(errors)
    if (errors.email) {
      emailRef.current?.focus()
      return
    }
    if (errors.password) {
      passwordRef.current?.focus()
      return
    }

    setSubmitting(true)
    try {
      await login(trimmedEmail, password)
      navigate(destination, { replace: true })
    } catch (error) {
      setFormError(messageFor(error))
      setPassword('')
      passwordRef.current?.focus()
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout>
      <div className="eyebrow">Welcome back</div>
      <h1 className="h1">Log in</h1>
      <p className="muted">Use your CivicConnect account.</p>

      {state.notice && <p role="status" className="banner banner-success">{state.notice}</p>}
      {formError && <p role="alert" className="banner banner-error">{formError}</p>}

      <form onSubmit={handleSubmit} noValidate>
        <TextField id="email" label="Email address" type="email" autoComplete="username" inputRef={emailRef}
          value={email} onChange={(e) => setEmail(e.target.value)} error={fieldErrors.email} disabled={submitting} />
        <PasswordField id="password" label="Password" autoComplete="current-password" inputRef={passwordRef}
          value={password} onChange={(e) => setPassword(e.target.value)} error={fieldErrors.password} disabled={submitting} />
        <button type="submit" className="btn btn-block" disabled={submitting}>
          {submitting ? 'Signing in…' : 'Log in'}
        </button>
      </form>

      <p className="muted" style={{ textAlign: 'center', marginTop: 22 }}>
        New here? <Link to="/register">Create an account</Link>
      </p>
      {import.meta.env.DEV && (
        <p className="hint" style={{ textAlign: 'center' }}>Local demo account: citizen1@demo.example (password is in the README).</p>
      )}
    </AuthLayout>
  )
}
