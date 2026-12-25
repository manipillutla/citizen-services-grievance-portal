import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { registerRequest } from '../api/auth'
import { ApiError } from '../api/errors'
import { useAuth } from '../auth/AuthContext'
import { CheckboxField } from '../components/FormControls'
import PasswordField from '../components/PasswordField'
import TextField from '../components/TextField'
import AuthLayout from '../layout/AuthLayout'

type FieldName = 'displayName' | 'email' | 'phone' | 'password' | 'confirmPassword' | 'terms'
type FieldErrors = Partial<Record<FieldName, string>>
type Values = Record<Exclude<FieldName, 'terms'>, string>

const FIELD_ORDER: FieldName[] = ['displayName', 'email', 'phone', 'password', 'confirmPassword', 'terms']

function validate(values: Values, terms: boolean): FieldErrors {
  const errors: FieldErrors = {}
  if (!values.displayName.trim()) errors.displayName = 'Please enter your name.'
  const email = values.email.trim()
  if (!email) errors.email = 'Please enter your email address.'
  else if (!email.includes('@')) errors.email = 'Please enter a valid email address.'
  if (values.phone.trim() && !/^\+?[0-9][0-9 ()-]{5,18}$/.test(values.phone.trim())) {
    errors.phone = 'Please enter a valid phone number, or leave it empty.'
  }
  if (!values.password) errors.password = 'Please choose a password.'
  else if (values.password.length < 10) errors.password = 'Use at least 10 characters.'
  if (values.confirmPassword !== values.password) errors.confirmPassword = 'The passwords do not match.'
  if (!terms) errors.terms = 'Please accept the terms to continue.'
  return errors
}

/** Frame AUTH-001 (registration) with the validation states from AUTH-001B. */
export default function RegisterPage() {
  const { status } = useAuth()
  const navigate = useNavigate()
  const [values, setValues] = useState<Values>({ displayName: '', email: '', phone: '', password: '', confirmPassword: '' })
  const [terms, setTerms] = useState(false)
  const [errors, setErrors] = useState<FieldErrors>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  if (status === 'authenticated') {
    return <Navigate to="/" replace />
  }

  function setValue(name: keyof Values, value: string) {
    setValues((current) => ({ ...current, [name]: value }))
  }

  function focusFirstError(found: FieldErrors) {
    const first = FIELD_ORDER.find((name) => found[name])
    if (first) document.getElementById(first)?.focus()
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFormError(null)
    const found = validate(values, terms)
    setErrors(found)
    if (Object.keys(found).length > 0) {
      focusFirstError(found)
      return
    }

    setSubmitting(true)
    try {
      await registerRequest({
        email: values.email.trim(),
        password: values.password,
        displayName: values.displayName.trim(),
        phone: values.phone.trim() || undefined,
      })
      navigate('/register/success', { replace: true, state: { name: values.displayName.trim(), email: values.email.trim() } })
    } catch (error) {
      if (error instanceof ApiError && error.fieldErrors.length > 0) {
        const serverErrors: FieldErrors = {}
        for (const problem of error.fieldErrors) {
          if (FIELD_ORDER.includes(problem.field as FieldName)) {
            serverErrors[problem.field as FieldName] ??= problem.message
          }
        }
        setErrors(serverErrors)
        focusFirstError(serverErrors)
      } else if (error instanceof ApiError && error.code === 'EMAIL_ALREADY_REGISTERED') {
        setErrors({ email: error.message })
        document.getElementById('email')?.focus()
      } else if (error instanceof ApiError) {
        setFormError(error.message)
      } else {
        setFormError('Something went wrong. Please try again.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout showDisclosure headline="Create an account in a minute.">
      <div className="eyebrow">Citizen registration</div>
      <h1 className="h1">Create your account</h1>
      <p className="muted">Create your citizen account to submit and track complaints.</p>

      {formError && <p role="alert" className="banner banner-error">{formError}</p>}

      <form onSubmit={handleSubmit} noValidate>
        <TextField id="displayName" label="Full name" autoComplete="name" value={values.displayName}
          onChange={(e) => setValue('displayName', e.target.value)} error={errors.displayName} />
        <TextField id="email" label="Email address" type="email" autoComplete="email" value={values.email}
          onChange={(e) => setValue('email', e.target.value)} error={errors.email} />
        <TextField id="phone" label="Mobile number (optional)" type="tel" autoComplete="tel" value={values.phone}
          onChange={(e) => setValue('phone', e.target.value)} error={errors.phone} />
        <PasswordField id="password" label="Password" autoComplete="new-password"
          hint="At least 10 characters. Avoid common passwords and your email address."
          value={values.password} onChange={(e) => setValue('password', e.target.value)} error={errors.password} />
        <PasswordField id="confirmPassword" label="Confirm password" autoComplete="new-password"
          value={values.confirmPassword} onChange={(e) => setValue('confirmPassword', e.target.value)} error={errors.confirmPassword} />
        <CheckboxField id="terms" label={<>I accept the <Link to="/terms" target="_blank">Terms</Link> and <Link to="/privacy" target="_blank">Privacy notice</Link></>} checked={terms}
          onChange={(e) => setTerms(e.target.checked)} />
        {errors.terms && <p className="field-error" style={{ marginTop: -10 }}>{errors.terms}</p>}
        <button type="submit" className="btn btn-block" disabled={submitting} style={{ marginTop: 16 }}>
          {submitting ? 'Creating account…' : 'Create account'}
        </button>
      </form>

      <p className="muted" style={{ textAlign: 'center', marginTop: 22 }}>
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </AuthLayout>
  )
}
