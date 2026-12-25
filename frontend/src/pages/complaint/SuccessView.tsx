import { useState } from 'react'
import { UploadEvidence } from '../attachment/AttachmentPanel'
import { Link } from 'react-router-dom'
import type { ComplaintCreated } from '../../api/complaints'
import { STATUS_LABEL } from './wizard'

/** Frame CIT-007: the complaint was received. */
export default function SuccessView({ created, onAnother, busy=false, children }: { created: ComplaintCreated; onAnother: () => void; busy?:boolean; children?:React.ReactNode }) {
  const [copyMessage,setCopyMessage]=useState('')
  async function copyReference(){
    try{await navigator.clipboard.writeText(created.referenceNumber);setCopyMessage('Reference copied.')}catch{setCopyMessage('Copy unavailable. Select the reference number to copy it manually.')}
  }
  return (
    <section className="card" style={{ maxWidth: 720, margin: '10px auto', textAlign: 'center', padding: 40 }} aria-labelledby="success-heading">
      <div className="big" style={{ color: 'var(--success)' }} aria-hidden="true">✓</div>
      <h1 className="h1" id="success-heading" tabIndex={-1}>Complaint submitted</h1>
      <p className="muted">Thank you. Your complaint has been received and routed for review.</p>
      <div className="refbox">
        <div className="tag">YOUR REFERENCE NUMBER</div>
        <div className="ref" data-testid="reference">{created.referenceNumber}</div>
        <button type="button" className="btn2 btn-sm" onClick={()=>void copyReference()}>Copy reference</button>{copyMessage&&<p className="mini" role="status">{copyMessage}</p>}<div className="mini">Keep this number to follow up on your complaint.</div>
      </div>
      <div style={{ textAlign: 'left' }}>
        <div className="kv"><span>Category</span><b>{created.categoryName} › {created.subcategoryName}</b></div>
        <div className="kv"><span>Status</span><b>{STATUS_LABEL[created.status] ?? created.status}</b></div>
        <div className="kv"><span>Department</span><b>{created.departmentName}</b></div>
        <div className="kv"><span>Next step</span><b>Review and assignment</b></div>
      </div>
      {children}
      {!busy&&<div style={{textAlign:"left"}}><UploadEvidence id={created.id} view="CITIZEN" /></div>}
      <div className="form-actions" style={{ justifyContent: 'center' }}>
        <Link className="btn" to={`/complaints/${created.id}`}>Track this complaint</Link>
        <Link className="btn2" to="/">Back to dashboard</Link>
        <button type="button" className="btn2" onClick={onAnother} disabled={busy}>Submit another complaint</button>
      </div>
    </section>
  )
}
