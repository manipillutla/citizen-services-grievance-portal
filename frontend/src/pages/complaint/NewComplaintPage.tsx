import { useEffect, useRef, useState } from 'react'
import { fetchAreas, fetchCatalogue } from '../../api/catalogue'
import { createComplaint, type ComplaintCreated } from '../../api/complaints'
import { attachmentError,uploadAttachment } from '../../api/attachments'
import { ApiError } from '../../api/errors'
import PageHeader from '../../components/PageHeader'
import { useLoad } from '../../forms/useLoad'
import { CategoryStep, DetailsStep, LocationStep, ReviewStep } from './steps'
import SuccessView from './SuccessView'
import { EMPTY_VALUES, FIELD_STEP, newIdempotencyKey, STEP_LABELS, toRequest, validateStep, type Errors, type WizardValues } from './wizard'

async function loadWizardData() {
  const [categories, areas] = await Promise.all([fetchCatalogue(), fetchAreas()])
  return { categories, areas }
}

/**
 * The citizen's complaint wizard (frames CIT-002 to CIT-007). Evidence is attached after the complaint is accepted, so the
 * wizard has five steps. One Idempotency-Key is kept for the whole attempt, so a retry after a lost response returns
 * the original complaint instead of creating a second one.
 */
export default function NewComplaintPage() {
  const { state, reload } = useLoad(loadWizardData)
  const [step, setStep] = useState(0)
  const [values, setValues] = useState<WizardValues>(EMPTY_VALUES)
  const [errors, setErrors] = useState<Errors>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  type Queued={file:File;key:string;status:'pending'|'uploaded'|'failed';error?:string}
  const [queued,setQueued]=useState<Queued[]>([])
  const [fileError,setFileError]=useState('')
  const [uploadBusy,setUploadBusy]=useState(false)
  const [created, setCreated] = useState<ComplaintCreated | null>(null)
  const keyRef = useRef(newIdempotencyKey())
  const submittingRef = useRef(false)
  const headingRef = useRef<HTMLHeadingElement>(null)
  const firstRender = useRef(true)

  useEffect(() => {
    if (firstRender.current) {
      firstRender.current = false
      return
    }
    headingRef.current?.focus()
  }, [step])

  if (state.status === 'loading') return <p role="status" className="page-status">Loading the complaint form…</p>
  if (state.status === 'error') {
    return (
      <div className="card" style={{ maxWidth: 560 }}>
        <p role="alert" className="banner banner-error">{state.message}</p>
        <button type="button" className="btn" onClick={reload}>Try again</button>
      </div>
    )
  }
  const { categories, areas } = state.data
  const category = categories.find((c) => c.id === values.categoryId)
  const subcategory = category?.subcategories.find((s) => s.id === values.subcategoryId)

  function change(patch: Partial<WizardValues>) {
    setValues((current) => ({ ...current, ...patch }))
    setErrors((current) => {
      const next = { ...current }
      for (const key of Object.keys(patch)) delete next[key]
      return next
    })
  }

  function next() {
    const found = validateStep(step, values)
    setErrors(found)
    if (Object.keys(found).length === 0) setStep(step + 1)
  }

  async function submit() {
    if (submittingRef.current) return
    for (let s = 0; s <= 4; s++) {
      const found = validateStep(s, values)
      if (Object.keys(found).length > 0) {
        setErrors(found)
        setStep(s)
        return
      }
    }
    submittingRef.current = true
    setSubmitting(true)
    setFormError(null)
    try {
      const result=await createComplaint(toRequest(values), keyRef.current)
      setCreated(result)
      await sendQueued(result.id,queued)
    } catch (error) {
      if (error instanceof ApiError && error.fieldErrors.length > 0) {
        const serverErrors: Errors = {}
        let target = 4
        for (const problem of error.fieldErrors) {
          serverErrors[problem.field] ??= problem.message
          target = Math.min(target, FIELD_STEP[problem.field] ?? 4)
        }
        setErrors(serverErrors)
        setStep(target)
        setFormError('Some details need attention before the complaint can be submitted.')
      } else {
        setFormError(error instanceof ApiError ? error.message : 'Something went wrong. Please try again.')
      }
    } finally {
      submittingRef.current = false
      setSubmitting(false)
    }
  }

  async function sendQueued(id:string,items:Queued[]){
    if(!items.some(f=>f.status!=='uploaded'))return
    setUploadBusy(true)
    for(const item of items){
      if(item.status==='uploaded')continue
      try{await uploadAttachment(id,'CITIZEN',item.file,item.key);setQueued(old=>old.map(f=>f.key===item.key?{...f,status:'uploaded',error:undefined}:f))}
      catch(e){setQueued(old=>old.map(f=>f.key===item.key?{...f,status:'failed',error:e instanceof Error?e.message:'Upload failed'}:f))}
    }
    setUploadBusy(false)
  }
  function selectFiles(files:FileList|null){
    if(!files)return
    setFileError('')
    const added:Queued[]=[]
    for(const file of Array.from(files)){
      const issue=attachmentError(file)
      if(issue){setFileError(issue);continue}
      if(queued.length+added.length>=10){setFileError('Choose at most 10 files.');break}
      added.push({file,key:crypto.randomUUID(),status:'pending'})
    }
    setQueued(old=>[...old,...added])
  }
  function startAnother() {
    keyRef.current = newIdempotencyKey()
    setValues(EMPTY_VALUES)
    setQueued([])
    setFileError('')
    setErrors({})
    setFormError(null)
    setCreated(null)
    setStep(0)
  }

  if (created) return <SuccessView created={created} onAnother={startAnother} busy={uploadBusy}>
    {queued.length>0&&<section className="card" style={{textAlign:'left'}}><h2 className="section">Selected evidence</h2>{queued.map(f=><p key={f.key}>{f.file.name} · {f.status==='uploaded'?'Uploaded':f.status==='failed'?'Failed: '+f.error:'Waiting to upload'}</p>)}
    {uploadBusy&&<p role="status">Uploading files to your accepted complaint…</p>}
    {queued.some(f=>f.status==='failed')&&<><p role="alert">Your complaint is saved. Retry the failed files now or from complaint details later.</p><button className="btn2" disabled={uploadBusy} onClick={()=>void sendQueued(created.id,queued)}>Retry failed evidence</button></>}</section>}
  </SuccessView>

  return (
    <>
      <PageHeader eyebrow="Service request" title="Submit a complaint" subtitle={`Step ${step + 1} of ${STEP_LABELS.length} · Fields marked * are required.`} />
      <ol className="wiz" aria-label="Progress">
        {STEP_LABELS.map((label, i) => (
          <li key={label} className={i < step ? 'done' : i === step ? 'on' : ''} aria-current={i === step ? 'step' : undefined}>
            {i + 1}. {label}
          </li>
        ))}
      </ol>

      <div className="wizard-layout">
        <form className="card" noValidate onSubmit={(e) => { e.preventDefault(); if (step === 4) void submit(); else next() }}>
          <h2 className="visually-hidden" tabIndex={-1} ref={headingRef}>Step {step + 1}: {STEP_LABELS[step]}</h2>
          {formError && <p role="alert" className="banner banner-error">{formError}</p>}
          {step === 0 && <CategoryStep categories={categories} values={values} errors={errors} onChange={change} />}
          {step === 1 && category && <DetailsStep category={category} subcategory={subcategory} values={values} errors={errors} onChange={change} />}
          {step === 2 && <LocationStep areas={areas} values={values} errors={errors} onChange={change} />}
          {step===3&&<><h2 className="section">Optional evidence</h2><p className="muted">Select photos or PDFs now. Files upload only after your complaint has been accepted. Files are kept in memory until submission.</p><div className="field"><label htmlFor="wizard-files">Choose evidence (JPEG, PNG, PDF; max 5 MB each)</label><input id="wizard-files" type="file" multiple accept=".jpg,.jpeg,.png,.pdf,image/jpeg,image/png,application/pdf" onChange={e=>{selectFiles(e.target.files);e.target.value=''}}/></div>{fileError&&<p role="alert" className="banner banner-error">{fileError}</p>}{queued.map(f=><div className="kv" key={f.key}><span>{f.file.name} ({Math.ceil(f.file.size/1024)} KB)</span><button type="button" className="btn2" onClick={()=>setQueued(old=>old.filter(x=>x.key!==f.key))}>Remove</button></div>)}<p className="mini">{queued.length}/10 selected. Avoid sensitive documents. Continue without files if not needed.</p></>}
          {step===4&&<p className="muted">{queued.length} evidence file(s) selected. <button type="button" className="btn2" onClick={()=>setStep(3)}>Edit evidence</button></p>}
          {step === 4 && category && <ReviewStep category={category} subcategory={subcategory} areas={areas} values={values} errors={errors}
            onEdit={setStep} onChange={change} />}
          <div className="form-actions">
            {step > 0 && <button type="button" className="btn2" onClick={() => setStep(step - 1)} disabled={submitting}>← Back</button>}
            <button type="submit" className="btn" disabled={submitting}>
              {step === 4 ? (submitting ? 'Submitting…' : 'Submit complaint') : 'Continue'}
            </button>
          </div>
        </form>


      </div>
    </>
  )
}
