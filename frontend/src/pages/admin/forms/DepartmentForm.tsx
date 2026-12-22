import { useState, type FormEvent } from 'react'
import { createDepartment, updateDepartment, type Department } from '../../../api/admin'
import { CheckboxField, TextAreaField } from '../../../components/FormControls'
import TextField from '../../../components/TextField'
import { splitApiError } from '../../../forms/apiErrors'

const CODE_PATTERN = /^[A-Z][A-Z0-9_]{1,39}$/

export default function DepartmentForm({ department, onSaved, onCancel }: { department?: Department; onSaved: () => void; onCancel: () => void }) {
  const [code, setCode] = useState(department?.code ?? '')
  const [name, setName] = useState(department?.name ?? '')
  const [description, setDescription] = useState(department?.description ?? '')
  const [contactEmail, setContactEmail] = useState(department?.contactEmail ?? '')
  const [active, setActive] = useState(department?.active ?? true)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFormError(null)
    const found: Record<string, string> = {}
    if (!department && !CODE_PATTERN.test(code)) {
      found.code = 'Use 2 to 40 capital letters, digits or underscores, starting with a letter.'
    }
    if (!name.trim()) found.name = 'Please enter a name.'
    if (contactEmail.trim() && !contactEmail.includes('@')) found.contactEmail = 'Please enter a valid email address.'
    setErrors(found)
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      if (department) {
        await updateDepartment(department.id, { name: name.trim(), description: description.trim(), contactEmail: contactEmail.trim(), active })
      } else {
        await createDepartment({ code, name: name.trim(), description: description.trim() || undefined, contactEmail: contactEmail.trim() || undefined })
      }
      onSaved()
    } catch (error) {
      const split = splitApiError(error, { CODE_ALREADY_EXISTS: 'code' })
      setErrors(split.fields)
      setFormError(split.form)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate>
      {formError && <p role="alert" className="banner banner-error">{formError}</p>}
      <TextField id="dept-code" label="Code" value={code} disabled={!!department}
        onChange={(e) => setCode(e.target.value.toUpperCase())} error={errors.code}
        hint={department ? 'The code cannot be changed.' : 'Capital letters, digits and underscores, for example PARKS.'} />
      <TextField id="dept-name" label="Name" value={name} onChange={(e) => setName(e.target.value)} error={errors.name} />
      <TextAreaField id="dept-description" label="Description (optional)" value={description}
        onChange={(e) => setDescription(e.target.value)} error={errors.description} />
      <TextField id="dept-email" label="Contact email (optional)" type="email" value={contactEmail}
        onChange={(e) => setContactEmail(e.target.value)} error={errors.contactEmail} />
      {department && (
        <CheckboxField id="dept-active" label="Active" checked={active} disabled={department.triage}
          onChange={(e) => setActive(e.target.checked)}
          hint={department.triage ? 'Central Triage is required by the system and cannot be deactivated.' : undefined} />
      )}
      <div className="form-actions">
        <button type="submit" className="btn" disabled={submitting}>{submitting ? 'Saving…' : 'Save department'}</button>
        <button type="button" className="btn2" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  )
}
