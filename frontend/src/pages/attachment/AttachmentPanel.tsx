import { useState,useCallback,useRef } from 'react'
import { attachmentError,downloadAttachment,listAttachments,uploadAttachment } from '../../api/attachments'
import type { Attachment } from '../../api/attachments'
import type { ComplaintView } from '../../api/workflow'
import { useLoad } from '../../forms/useLoad'
export function UploadEvidence({id,view,onUploaded}:{id:string;view:ComplaintView;onUploaded?:()=>void}){
 const input=useRef<HTMLInputElement>(null),running=useRef(false)
 const [pending,setPending]=useState<{file:File;key:string}|null>(null)
 const [visibility,setVisibility]=useState('CITIZEN_VISIBLE'),[context,setContext]=useState(view==='OFFICER'?'RESOLUTION':'SUBMISSION')
 const [busy,setBusy]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState('')
 async function upload(){
  if(!pending||running.current)return
  running.current=true;setBusy(true);setError('');setNotice('')
  try{await uploadAttachment(id,view,pending.file,pending.key,visibility,context);setPending(null);if(input.current)input.current.value='';setNotice('Evidence uploaded.');onUploaded?.()}
  catch(e){setError(e instanceof Error?e.message:'Upload failed. Try again with the same file.')}
  finally{running.current=false;setBusy(false)}
 }
 return <div className="workflow-actions"><div className="field"><label htmlFor={'file-'+id}>Add evidence (JPEG, PNG or PDF; max 5 MB)</label><input ref={input} id={'file-'+id} type="file" accept=".jpg,.jpeg,.png,.pdf,image/jpeg,image/png,application/pdf" disabled={busy}
 onChange={e=>{setNotice('');const file=e.currentTarget.files?.[0];const issue=file?attachmentError(file):null;setError(issue??'');setPending(file&&!issue?{file,key:crypto.randomUUID()}:null)}}/></div>
 {view==='OFFICER'&&<div className="field"><label htmlFor={'visibility-'+id}>Evidence visibility</label><select id={'visibility-'+id} value={visibility} disabled={busy} onChange={e=>setVisibility(e.target.value)}><option value="CITIZEN_VISIBLE">Citizen visible</option><option value="INTERNAL">Internal only</option></select></div>}
 <div className="field"><label htmlFor={'purpose-'+id}>Evidence context</label><select id={'purpose-'+id} value={context} disabled={busy} onChange={e=>setContext(e.target.value)}>{view==='CITIZEN'?<option value="SUBMISSION">Complaint evidence</option>:<option value="RESOLUTION">Resolution evidence</option>}<option value="MESSAGE">Follow-up evidence</option></select></div>
 <p className="muted">Up to 10 files per complaint. Do not upload identity documents, financial details or other unnecessary personal information.</p>
 {error&&<p className="banner banner-error" role="alert">{error} Your complaint is already saved; you can retry here.</p>}
 {notice&&<p className="banner banner-success" role="status">{notice}</p>}
 <button type="button" className="btn2" disabled={busy||!pending} onClick={()=>void upload()}>{busy?'Uploading…':error&&pending?'Retry evidence upload':'Upload evidence'}</button></div>
}
export default function AttachmentPanel({id,view,active}:{id:string;view:ComplaintView;active:boolean}){
 const [expanded,setExpanded]=useState(false)
 return <section className="card workflow-actions"><h2 className="section">Evidence attachments</h2>
 {!expanded?<button className="btn2" type="button" onClick={()=>setExpanded(true)}>View evidence and attachments</button>:<Files id={id} view={view} active={active}/>}</section>
}
function Files({id,view,active}:{id:string;view:ComplaintView;active:boolean}){
 const loader=useCallback(()=>listAttachments(id,view),[id,view])
 const {state,reload}=useLoad(loader)
 const [error,setError]=useState(''),[downloading,setDownloading]=useState<string|null>(null)
 async function download(item:Attachment){setDownloading(item.id);setError('');try{await downloadAttachment(id,view,item)}catch(e){setError(e instanceof Error?e.message:'Download failed.')}finally{setDownloading(null)}}
 return <>{state.status==='loading'&&<p role="status">Loading evidence…</p>}{state.status==='error'&&<p role="alert" className="banner banner-error">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&<>{state.data.length===0?<p className="muted">No evidence attached yet.</p>:<div className="table-wrap"><table className="table"><thead><tr><th>File</th><th>Added by</th><th>Cycle</th><th>Size</th><th>Download</th></tr></thead><tbody>{state.data.map(f=><tr key={f.id}><td>{f.filename}</td><td>{f.uploaderRole}{f.visibility==='INTERNAL'&&<small> · Internal</small>}{f.context&&<small> · {f.context}</small>}</td><td>{f.cycle}</td><td>{Math.ceil(f.size/1024)} KB</td><td><button className="btn2 btn-sm" disabled={downloading!==null} onClick={()=>void download(f)}>{downloading===f.id?'Downloading…':'Download'}</button></td></tr>)}</tbody></table></div>}
 {active&&(view==='CITIZEN'||view==='OFFICER')&&state.data.length<10&&<UploadEvidence id={id} view={view} onUploaded={reload}/>}</>}
 {error&&<p role="alert" className="banner banner-error">{error}</p>}</>
}
