import type { Area, CatalogueCategory, CatalogueSubcategory } from '../../api/catalogue'
import { CheckboxField, SelectField, TextAreaField } from '../../components/FormControls'
import TextField from '../../components/TextField'
import { todayIso, type Answer, type Errors, type WizardValues } from './wizard'

type Change = (patch: Partial<WizardValues>) => void

/** Frame CIT-002: choose the closest category. */
export function CategoryStep({ categories, values, errors, onChange }: {
  categories: CatalogueCategory[]; values: WizardValues; errors: Errors; onChange: Change
}) {
  return (
    <fieldset className="field" style={{ border: 0, padding: 0, margin: 0 }}>
      <legend className="section" style={{ marginTop: 0 }}>Select a service category</legend>
      <div className="catgrid" role="radiogroup" aria-label="Service category">
        {categories.map((c) => {
          const sample = c.subcategories.slice(0, 2).map((s) => s.name).join(', ')
          return (
            <button key={c.id} type="button" role="radio" aria-checked={values.categoryId === c.id}
              className={values.categoryId === c.id ? 'catcard on' : 'catcard'}
              onClick={() => onChange({ categoryId: c.id, subcategoryId: '', safetyRisk: '', multipleLocations: '', facilityOutage: '' })}>
              <b>{c.name}</b>
              <span>{sample ? `${sample}…` : 'No subcategories available'}</span>
            </button>
          )
        })}
      </div>
      {errors.categoryId && <p className="field-error" role="alert">{errors.categoryId}</p>}
    </fieldset>
  )
}

function AnswerSelect({ id, label, value, onChange }: { id: string; label: string; value: Answer; onChange: (a: Answer) => void }) {
  return (
    <SelectField id={id} label={label} value={value} onChange={(e) => onChange(e.target.value as Answer)}>
      <option value="">Don’t know</option>
      <option value="no">No</option>
      <option value="yes">Yes</option>
    </SelectField>
  )
}

/** Frame CIT-003: what happened. The extra questions depend on the chosen subcategory. */
export function DetailsStep({ category, subcategory, values, errors, onChange }: {
  category: CatalogueCategory; subcategory?: CatalogueSubcategory; values: WizardValues; errors: Errors; onChange: Change
}) {
  return (
    <>
      <h2 className="section" style={{ marginTop: 0 }}>Complaint details</h2>
      <SelectField id="category-readonly" label="Category" value={category.id} disabled onChange={() => {}}>
        <option value={category.id}>{category.name}</option>
      </SelectField>
      <SelectField id="subcategory" label="Subcategory *" value={values.subcategoryId} error={errors.subcategoryId}
        onChange={(e) => onChange({ subcategoryId: e.target.value, safetyRisk: '', multipleLocations: '', facilityOutage: '' })}>
        <option value="">Select a subcategory</option>
        {category.subcategories.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
      </SelectField>
      {subcategory?.formGuidance && <p className="hint" style={{ marginTop: -8 }}>{subcategory.formGuidance}</p>}
      <TextField id="title" label="Complaint title *" value={values.title} error={errors.title}
        hint="A short summary, 5 to 100 characters." onChange={(e) => onChange({ title: e.target.value })} />
      <TextAreaField id="description" label="Description *" value={values.description} error={errors.description}
        hint="Say what is wrong, since when, and anything that helps find it. At least 20 characters."
        onChange={(e) => onChange({ description: e.target.value })} />
      <div className="char-count" aria-live="polite">{values.description.trim().length} / 1000</div>
      <TextField id="incidentDate" label="Incident date (optional)" type="date" max={todayIso()} value={values.incidentDate}
        error={errors.incidentDate} onChange={(e) => onChange({ incidentDate: e.target.value })} />
      {subcategory?.askSafetyRisk && (
        <AnswerSelect id="safetyRisk" label="Is anyone at immediate risk?" value={values.safetyRisk} onChange={(a) => onChange({ safetyRisk: a })} />
      )}
      {subcategory?.askMultipleLocations && (
        <AnswerSelect id="multipleLocations" label="Are several locations or many people affected?" value={values.multipleLocations}
          onChange={(a) => onChange({ multipleLocations: a })} />
      )}
      {subcategory?.askFacilityOutage && (
        <AnswerSelect id="facilityOutage" label="Is an essential public facility out of service?" value={values.facilityOutage}
          onChange={(a) => onChange({ facilityOutage: a })} />
      )}
      {subcategory?.emergencyGuidanceRequired ? (
        <div className="alert err" role="note"><b>This kind of problem can be dangerous.</b> If there is immediate danger, contact the emergency services or the responsible utility first, then report it here.</div>
      ) : <div className="alert warn" role="note"><b>If someone is in danger or there is an emergency, call your local emergency number.</b> This portal is not an emergency service.</div>}
    </>
  )
}

/** Frame CIT-004: where it is. */
export function LocationStep({ areas, values, errors, onChange }: { areas: Area[]; values: WizardValues; errors: Errors; onChange: Change }) {
  return (
    <>
      <h2 className="section" style={{ marginTop: 0 }}>Where is the problem?</h2>
      <SelectField id="areaId" label="Ward" value={values.areaId} error={errors.areaId}
        hint="Choose the ward if you know it." onChange={(e) => onChange({ areaId: e.target.value })}>
        <option value="">Not sure</option>
        {areas.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
      </SelectField>
      <TextField id="locality" label="Area / locality *" value={values.locality} error={errors.locality}
        onChange={(e) => onChange({ locality: e.target.value })} />
      <TextField id="streetOrLandmark" label="Street or landmark *" value={values.streetOrLandmark} error={errors.streetOrLandmark}
        onChange={(e) => onChange({ streetOrLandmark: e.target.value })} />
      <TextField id="postalCode" label="Postal code (optional)" value={values.postalCode} error={errors.postalCode}
        hint="Use demo values only." onChange={(e) => onChange({ postalCode: e.target.value })} />
    </>
  )
}

/** Frame CIT-006: check everything before sending. */
export function ReviewStep({ category, subcategory, areas, values, errors, onEdit, onChange }: {
  category: CatalogueCategory; subcategory?: CatalogueSubcategory; areas: Area[]; values: WizardValues; errors: Errors
  onEdit: (step: number) => void; onChange: Change
}) {
  const ward = areas.find((a) => a.id === values.areaId)?.name
  const answerText = (a: Answer) => (a === 'yes' ? 'Yes' : a === 'no' ? 'No' : 'Don’t know')
  const edit = (step: number, label: string) => (
    <button type="button" className="btn2 btn-sm review-edit" onClick={() => onEdit(step)} aria-label={`Edit ${label}`}>Edit</button>
  )
  return (
    <>
      <h2 className="section" style={{ marginTop: 0 }}>Review your complaint</h2>
      <div className="kv"><span>Category</span><b>{category.name} › {subcategory?.name}{edit(0, 'category')}</b></div>
      <div className="kv"><span>Title</span><b>{values.title.trim()}{edit(1, 'details')}</b></div>
      <div className="kv"><span>Description</span><b style={{ textAlign: 'right', maxWidth: '60%' }}>{values.description.trim()}</b></div>
      {values.incidentDate && <div className="kv"><span>Incident date</span><b>{values.incidentDate}</b></div>}
      {subcategory?.askSafetyRisk && <div className="kv"><span>Anyone at immediate risk?</span><b>{answerText(values.safetyRisk)}</b></div>}
      {subcategory?.askMultipleLocations && <div className="kv"><span>Several locations or many people?</span><b>{answerText(values.multipleLocations)}</b></div>}
      {subcategory?.askFacilityOutage && <div className="kv"><span>Essential facility out of service?</span><b>{answerText(values.facilityOutage)}</b></div>}
      <div className="kv"><span>Location</span><b>{[ward, values.locality.trim(), values.streetOrLandmark.trim()].filter(Boolean).join(' · ')}{edit(2, 'location')}</b></div>
      <p className="hint">Selected photos and documents will be uploaded after complaint acceptance. You can retry from complaint details.</p>
      <CheckboxField id="confirmed" label="I confirm the details are accurate and contain no sensitive personal information."
        checked={values.confirmed} onChange={(e) => onChange({ confirmed: e.target.checked })} />
      {errors.confirmed && <p className="field-error" role="alert">{errors.confirmed}</p>}
    </>
  )
}
