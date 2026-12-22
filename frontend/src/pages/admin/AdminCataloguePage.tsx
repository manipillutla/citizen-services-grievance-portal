import { useState, type FormEvent } from 'react'
import {
  createCategory, createSubcategory, listCategories, listDepartments, listPriorityPolicies, listSubcategories,
  updateCategory, updateSubcategory, type CategoryAdmin, type Department, type PriorityPolicy, type SubcategoryAdmin,
} from '../../api/admin'
import { CheckboxField, SelectField, TextAreaField } from '../../components/FormControls'
import TextField from '../../components/TextField'
import { splitApiError } from '../../forms/apiErrors'
import { useLoad } from '../../forms/useLoad'

const CATEGORY_CODE = /^[A-Z][A-Z0-9_]{1,39}$/
const SUBCATEGORY_CODE = /^[A-Z][A-Z0-9_]{1,59}$/

interface CatalogueData {
  categories: CategoryAdmin[]
  subcategories: SubcategoryAdmin[]
  departments: Department[]
  policies: PriorityPolicy[]
}

async function loadCatalogue(): Promise<CatalogueData> {
  const [categories, subcategories, departments, policies] = await Promise.all([
    listCategories(), listSubcategories(), listDepartments(), listPriorityPolicies(),
  ])
  return { categories, subcategories, departments, policies }
}

type Editor =
  | { kind: 'category'; category?: CategoryAdmin }
  | { kind: 'subcategory'; categoryId: string; subcategory?: SubcategoryAdmin }
  | null

export default function AdminCataloguePage() {
  const { state, reload } = useLoad(loadCatalogue)
  const [editor, setEditor] = useState<Editor>(null)
  const [notice, setNotice] = useState<string | null>(null)

  function saved(message: string) {
    setEditor(null)
    setNotice(message)
    reload()
  }

  if (state.status === 'loading') return <p role="status">Loading the catalogue…</p>
  if (state.status === 'error') return <p role="alert" className="banner banner-error">{state.message}</p>

  const { categories, subcategories, departments, policies } = state.data
  const departmentName = new Map(departments.map((d) => [d.id, d.name]))
  const policyName = new Map(policies.map((p) => [p.id, p.name]))

  return (
    <section aria-labelledby="catalogue-heading">
      <div className="toolbar">
        <h2 id="catalogue-heading">Categories and subcategories</h2>
        <button type="button" onClick={() => { setNotice(null); setEditor({ kind: 'category' }) }}>Add category</button>
      </div>
      <p className="hint">
        Nothing is deleted. Deactivated items disappear from the complaint form, while existing complaints keep them.
        A category without a default department sends its complaints to Central Triage.
      </p>

      {notice && <p role="status" className="banner banner-success">{notice}</p>}

      {editor?.kind === 'category' && (
        <CategoryForm key={editor.category?.id ?? 'new-category'} category={editor.category}
          departments={departments} onSaved={() => saved('Category saved.')} onCancel={() => setEditor(null)} />
      )}
      {editor?.kind === 'subcategory' && (
        <SubcategoryForm key={editor.subcategory?.id ?? `new-sub-${editor.categoryId}`}
          categoryId={editor.categoryId} subcategory={editor.subcategory} policies={policies}
          onSaved={() => saved('Subcategory saved.')} onCancel={() => setEditor(null)} />
      )}

      {categories.map((category) => {
        const children = subcategories.filter((s) => s.categoryId === category.id)
        return (
          <article key={category.id} className="card" aria-labelledby={`cat-${category.id}`}>
            <div className="toolbar">
              <h3 id={`cat-${category.id}`}>
                {category.name} <span className="code">({category.code})</span>{' '}
                {!category.active && <span className="badge badge-off">Inactive</span>}
              </h3>
              <div className="form-actions">
                <button type="button" aria-label={`Edit category ${category.name}`}
                  onClick={() => { setNotice(null); setEditor({ kind: 'category', category }) }}>Edit</button>
                <button type="button" aria-label={`Add subcategory to ${category.name}`}
                  onClick={() => { setNotice(null); setEditor({ kind: 'subcategory', categoryId: category.id }) }}>
                  Add subcategory
                </button>
              </div>
            </div>
            <p className="hint">
              Default department:{' '}
              {category.defaultDepartmentId
                ? departmentName.get(category.defaultDepartmentId) ?? 'Unknown'
                : 'none (Central Triage)'}
            </p>
            {children.length === 0 && <p className="hint">No subcategories yet.</p>}
            <ul className="plain-list">
              {children.map((s) => (
                <li key={s.id}>
                  <span>
                    {s.name} <span className="code">({s.code})</span>{' '}
                    <span className="hint">base priority: {policyName.get(s.priorityPolicyId) ?? 'unknown'}</span>{' '}
                    {!s.active && <span className="badge badge-off">Inactive</span>}
                  </span>
                  <button type="button" aria-label={`Edit subcategory ${s.name}`}
                    onClick={() => { setNotice(null); setEditor({ kind: 'subcategory', categoryId: category.id, subcategory: s }) }}>
                    Edit
                  </button>
                </li>
              ))}
            </ul>
          </article>
        )
      })}
    </section>
  )
}

// ---------------------------------------------------------------------------------------------- category form

function CategoryForm({ category, departments, onSaved, onCancel }: {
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
    if (!category && !CATEGORY_CODE.test(code)) {
      found.code = 'Use 2 to 40 capital letters, digits or underscores, starting with a letter.'
    }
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
    <form onSubmit={handleSubmit} noValidate className="card" aria-labelledby="category-form-heading">
      <h3 id="category-form-heading">{category ? `Edit category ${category.name}` : 'Add category'}</h3>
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
        <button type="submit" disabled={submitting}>{submitting ? 'Saving…' : 'Save category'}</button>
        <button type="button" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  )
}

// ------------------------------------------------------------------------------------------- subcategory form

function SubcategoryForm({ categoryId, subcategory, policies, onSaved, onCancel }: {
  categoryId: string; subcategory?: SubcategoryAdmin; policies: PriorityPolicy[]; onSaved: () => void; onCancel: () => void
}) {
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
    if (!subcategory && !SUBCATEGORY_CODE.test(code)) {
      found.code = 'Use 2 to 60 capital letters, digits or underscores, starting with a letter.'
    }
    if (!name.trim()) found.name = 'Please enter a name.'
    if (!policyId) found.priorityPolicyId = 'Please choose a base priority.'
    const order = Number(sortOrder)
    if (!Number.isInteger(order) || order < 0) found.sortOrder = 'Enter a whole number, 0 or more.'
    setErrors(found)
    if (Object.keys(found).length > 0) return

    const flags = {
      emergencyGuidanceRequired: emergency, askSafetyRisk: safety,
      askMultipleLocations: multiple, askFacilityOutage: outage,
    }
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
    <form onSubmit={handleSubmit} noValidate className="card" aria-labelledby="subcategory-form-heading">
      <h3 id="subcategory-form-heading">{subcategory ? `Edit subcategory ${subcategory.name}` : 'Add subcategory'}</h3>
      {formError && <p role="alert" className="banner banner-error">{formError}</p>}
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
        <CheckboxField id="sub-emergency" label="Show emergency guidance" checked={emergency}
          onChange={(e) => setEmergency(e.target.checked)} />
        <CheckboxField id="sub-safety" label="Ask: is there an immediate safety risk?" checked={safety}
          onChange={(e) => setSafety(e.target.checked)} />
        <CheckboxField id="sub-multiple" label="Ask: are several locations or many people affected?" checked={multiple}
          onChange={(e) => setMultiple(e.target.checked)} />
        <CheckboxField id="sub-outage" label="Ask: is an essential public facility out of service?" checked={outage}
          onChange={(e) => setOutage(e.target.checked)} />
      </fieldset>
      {subcategory && <CheckboxField id="sub-active" label="Active" checked={active}
        onChange={(e) => setActive(e.target.checked)} hint="Inactive subcategories are hidden from the complaint form." />}
      <div className="form-actions">
        <button type="submit" disabled={submitting}>{submitting ? 'Saving…' : 'Save subcategory'}</button>
        <button type="button" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  )
}
