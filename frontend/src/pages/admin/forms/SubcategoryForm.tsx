import { useState, type FormEvent } from 'react'
import { createSubcategory, updateSubcategory, type CategoryAdmin, type PriorityPolicy, type SubcategoryAdmin } from '../../../api/admin'
import { CheckboxField, SelectField, TextAreaField } from '../../../components/FormControls'
import TextField from '../../../components/TextField'
import { splitApiError } from '../../../forms/apiErrors'

const SUBCATEGORY_CODE = /^[A-Z][A-Z0-9_]{1,59}$/

export default function SubcategoryForm({ subcategory, categories, defaultCategoryId, policies, onSaved, onCancel }: {
  subcategory?: SubcategoryAdmin; categories: CategoryAdmin[]; defaultCategoryId?: string; policies: PriorityPolicy[]
  onSaved: () => void; onCancel: () => void
}) {
  const [categoryId, setCategoryId] = useState(subcategory?.categoryId ?? defaultCategoryId ?? categories[0]?.id ?? '')
  const [code, setCode] = useState(subcategory?.code ?? '')
  const [name, setName] = useState(subcategory?.name ?? '')
  const [description, setDescription] = useState(subcategory?.description ?? '')
  const [guidance, setGuidance] = useState(subcategory?.formGuidance ?? '')
  const [sortOrder, setSortOrder] = useState(String(subcategory?.sortOrder ?? 0))
  const [policyId, setPolicyId] = useState(subcategory?.priorityPolicyId ?? policies[0]?.id ?? '')
  const [emergency, setEmergency] = useState(subcategory?.emergencyGuidanceRequired ?? false)
  const [safety, setSafety] = useState(subcategory?.askSafetyRisk ?? false)
  const [multiple, setMultiple] = useState(subcategory?.askMultipleLocations ?? false)
  const [outage, setOutage] = useState(subcategory?.askFacilityOutage ?? false)
  const [active, setActive] = useState(subcategory?.active ?? true)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFormError(null)
    const found: Record<string, string> = {}
    if (!subcategory && !categoryId) found.categoryId = 'Please choose a category.'
    if (!subcategory && !SUBCATEGORY_CODE.test(code)) found.code = 'Use 2 to 60 capital letters, digits or underscores, starting with a letter.'
    if (!name.trim()) found.name = 'Please enter a name.'
    if (!policyId) found.priorityPolicyId = 'Please choose a base priority.'
    const order = Number(sortOrder)
    if (!Number.isInteger(order) || order < 0) found.sortOrder = 'Enter a whole number, 0 or more.'
    setErrors(found)
    if (Object.keys(found).length > 0) return

    const flags = { emergencyGuidanceRequired: emergency, askSafetyRisk: safety, askMultipleLocations: multiple, askFacilityOutage: outage }
    setSubmitting(true)
    try {
      if (subcategory) {
        await updateSubcategory(subcategory.id, {
          name: name.trim(), description: description.trim(), formGuidance: guidance.trim(),
          sortOrder: order, priorityPolicyId: policyId, active, ...flags,
        })
      } else {
        await createSubcategory({
          categoryId, code, name: name.trim(), description: description.trim() || undefined,
          formGuidance: guidance.trim() || undefined, sortOrder: order, priorityPolicyId: policyId, ...flags,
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
      <SelectField id="sub-category" label="Category" value={categoryId} disabled={!!subcategory}
        onChange={(e) => setCategoryId(e.target.value)} error={errors.categoryId}
        hint={subcategory ? 'A subcategory cannot move to another category.' : undefined}>
        {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
      </SelectField>
      <TextField id="sub-code" label="Code" value={code} disabled={!!subcategory}
        onChange={(e) => setCode(e.target.value.toUpperCase())} error={errors.code}
        hint={subcategory ? 'The code cannot be changed.' : 'Capital letters, digits and underscores, for example ROAD_POTHOLE.'} />
      <TextField id="sub-name" label="Name" value={name} onChange={(e) => setName(e.target.value)} error={errors.name} />
      <TextAreaField id="sub-description" label="Description (optional)" value={description}
        onChange={(e) => setDescription(e.target.value)} error={errors.description} />
      <TextAreaField id="sub-guidance" label="Guidance shown on the complaint form (optional)" value={guidance}
        onChange={(e) => setGuidance(e.target.value)} error={errors.formGuidance} />
      <TextField id="sub-order" label="Display order" type="number" min={0} value={sortOrder}
        onChange={(e) => setSortOrder(e.target.value)} error={errors.sortOrder} />
      <SelectField id="sub-policy" label="Base priority" value={policyId} onChange={(e) => setPolicyId(e.target.value)}
        error={errors.priorityPolicyId}
        hint="The starting priority. Answers to the questions below can raise it; citizens never choose a priority.">
        {policies.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
      </SelectField>
      <fieldset className="field">
        <legend>Complaint form questions</legend>
        <CheckboxField id="sub-emergency" label="Show emergency guidance" checked={emergency} onChange={(e) => setEmergency(e.target.checked)} />
        <CheckboxField id="sub-safety" label="Ask: is there an immediate safety risk?" checked={safety} onChange={(e) => setSafety(e.target.checked)} />
        <CheckboxField id="sub-multiple" label="Ask: are several locations or many people affected?" checked={multiple} onChange={(e) => setMultiple(e.target.checked)} />
        <CheckboxField id="sub-outage" label="Ask: is an essential public facility out of service?" checked={outage} onChange={(e) => setOutage(e.target.checked)} />
      </fieldset>
      {subcategory && <CheckboxField id="sub-active" label="Active" checked={active}
        onChange={(e) => setActive(e.target.checked)} hint="Inactive subcategories are hidden from the complaint form." />}
      <div className="form-actions">
        <button type="submit" className="btn" disabled={submitting}>{submitting ? 'Saving…' : 'Save subcategory'}</button>
        <button type="button" className="btn2" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  )
}
