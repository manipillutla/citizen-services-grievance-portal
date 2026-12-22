import { useState, type FormEvent } from 'react'
import { createCategory, updateCategory, type CategoryAdmin, type Department } from '../../../api/admin'
import { CheckboxField, SelectField, TextAreaField } from '../../../components/FormControls'
import TextField from '../../../components/TextField'
import { splitApiError } from '../../../forms/apiErrors'

const CATEGORY_CODE = /^[A-Z][A-Z0-9_]{1,39}$/

export default function CategoryForm({ category, departments, onSaved, onCancel }: {
  category?: CategoryAdmin; departments: Department[]; onSaved: () => void; onCancel: () => void
}) {
  const [code, setCode] = useState(category?.code ?? '')
  const [name, setName] = useState(category?.name ?? '')
  const [description, setDescription] = useState(category?.description ?? '')
  const [sortOrder, setSortOrder] = useState(String(category?.sortOrder ?? 0))
  const [departmentId, setDepartmentId] = useState(category?.defaultDepartmentId ?? '')
  const [active, setActive] = useState(category?.active ?? true)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const choices = departments.filter((d) => d.active && !d.triage)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFormError(null)
    const found: Record<string, string> = {}
    if (!category && !CATEGORY_CODE.test(code)) found.code = 'Use 2 to 40 capital letters, digits or underscores, starting with a letter.'
    if (!name.trim()) found.name = 'Please enter a name.'
    const order = Number(sortOrder)
    if (!Number.isInteger(order) || order < 0) found.sortOrder = 'Enter a whole number, 0 or more.'
    setErrors(found)
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      if (category) {
        await updateCategory(category.id, {
          name: name.trim(), description: description.trim(), sortOrder: order, active,
          defaultDepartmentId: departmentId || undefined,
          clearDefaultDepartment: departmentId ? undefined : true,
        })
      } else {
        await createCategory({
          code, name: name.trim(), description: description.trim() || undefined, sortOrder: order,
          defaultDepartmentId: departmentId || undefined,
        })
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
      <TextField id="cat-code" label="Code" value={code} disabled={!!category}
        onChange={(e) => setCode(e.target.value.toUpperCase())} error={errors.code}
        hint={category ? 'The code cannot be changed.' : 'Capital letters, digits and underscores, for example ROAD.'} />
      <TextField id="cat-name" label="Name" value={name} onChange={(e) => setName(e.target.value)} error={errors.name} />
      <TextAreaField id="cat-description" label="Description (optional)" value={description}
        onChange={(e) => setDescription(e.target.value)} error={errors.description} />
      <TextField id="cat-order" label="Display order" type="number" min={0} value={sortOrder}
        onChange={(e) => setSortOrder(e.target.value)} error={errors.sortOrder} />
      <SelectField id="cat-department" label="Default department" value={departmentId}
        onChange={(e) => setDepartmentId(e.target.value)} error={errors.defaultDepartmentId}
        hint="Complaints in this category are routed here. Leave empty to send them to Central Triage.">
        <option value="">None (Central Triage)</option>
        {choices.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
      </SelectField>
      {category && <CheckboxField id="cat-active" label="Active" checked={active}
        onChange={(e) => setActive(e.target.checked)} hint="Inactive categories are hidden from the complaint form." />}
      <div className="form-actions">
        <button type="submit" className="btn" disabled={submitting}>{submitting ? 'Saving…' : 'Save category'}</button>
        <button type="button" className="btn2" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  )
}
