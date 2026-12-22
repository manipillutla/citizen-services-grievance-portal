import { useState, type InputHTMLAttributes, type Ref } from 'react'

interface Props extends Omit<InputHTMLAttributes<HTMLInputElement>, 'id' | 'type'> {
  id: string
  label: string
  error?: string
  hint?: string
  inputRef?: Ref<HTMLInputElement>
}

/** Password input with a Show/Hide control (design frame AUTH-003). */
export default function PasswordField({ id, label, error, hint, inputRef, ...rest }: Props) {
  const [visible, setVisible] = useState(false)
  const described = [hint ? `${id}-hint` : null, error ? `${id}-error` : null].filter(Boolean).join(' ') || undefined
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <div className="pw-wrap">
        <input id={id} ref={inputRef} type={visible ? 'text' : 'password'} aria-invalid={error ? true : undefined}
          aria-describedby={described} {...rest} />
        <button type="button" className="pw-toggle" aria-pressed={visible} onClick={() => setVisible((v) => !v)}>
          {visible ? 'Hide' : 'Show'}<span className="visually-hidden"> password</span>
        </button>
      </div>
      {hint && <p id={`${id}-hint`} className="hint">{hint}</p>}
      {error && <p id={`${id}-error`} className="field-error">{error}</p>}
    </div>
  )
}
