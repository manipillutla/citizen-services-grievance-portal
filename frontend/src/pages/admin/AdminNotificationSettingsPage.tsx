import {useState} from 'react'
import {Link,useSearchParams} from 'react-router-dom'
import {apiFetch} from '../../api/http'
import {useLoad} from '../../forms/useLoad'
import PageHeader from '../../components/PageHeader'
type Template={eventType:string;label:string;version:number}
type Closure={enabled:boolean;reminderDays:number;closureDays:number;version:number}
type Config={templates:Template[];closure:Closure}
const base='/api/v1/admin/notification-settings'
const loader=()=>apiFetch<Config>(base)
export default function AdminNotificationSettingsPage(){
 const {state,reload}=useLoad(loader)
 const [params]=useSearchParams()
 const closure=params.get("tab")==="closure"
 return <><PageHeader eyebrow="Administration" title="Notification settings" subtitle="Configure in-app notification wording and the automatic resolution review period."/>
 <nav className="account-tabs" aria-label="Notification settings sections"><Link to="/admin/notification-settings" aria-current={!closure?'page':undefined}>Templates</Link><Link to="/admin/notification-settings?tab=closure" aria-current={closure?'page':undefined}>Automatic closure</Link></nav>
 {state.status==='loading' &&<p role="status">Loading settings…</p>}
 {state.status==='error'&&<p className="banner banner-error" role="alert">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&closure&&<ClosureForm key={state.data.closure.version} initial={state.data.closure} reload={reload}/>}
 {state.status==='ready'&&!closure&&<section className="card workflow-actions"><h2 className="section">In-app notification templates</h2><p className="muted">Recipients and complaint reference are determined automatically. No SMS or email is sent.</p>
 {state.data.templates.map(t=><TemplateForm key={t.eventType+t.version} initial={t} reload={reload}/>)}</section>}</>
}
function ClosureForm({initial,reload}:{initial:Closure;reload:()=>void}){
 const [v,setV]=useState(initial),[busy,setBusy]=useState(false),[err,setErr]=useState('')
 async function save(){setBusy(true);setErr('');try{await apiFetch(base+'/closure',{method:'PUT',body:v});reload()}catch(e){setErr(e instanceof Error?e.message:'Unable to save.')}finally{setBusy(false)}}
 return <form className="card" onSubmit={e=>{e.preventDefault();void save()}}><h2 className="section">Automatic closure</h2><label><input type="checkbox" checked={v.enabled} onChange={e=>setV({...v,enabled:e.target.checked})}/> Enable automatic closure</label>
 <p className="muted">Days are calendar days. New resolutions snapshot the current periods. Disable pauses scheduled closure; a reminder must precede closure by at least two days. Legacy resolutions are not automatically scheduled.</p>
 <div className="field"><label htmlFor="reminder-days">Reminder after days</label><input id="reminder-days" type="number" min={1} max={29} required value={v.reminderDays} onChange={e=>setV({...v,reminderDays:Number(e.target.value)})}/></div>
 <div className="field"><label htmlFor="closure-days">Close after days</label><input id="closure-days" type="number" min={2} max={30} required value={v.closureDays} onChange={e=>setV({...v,closureDays:Number(e.target.value)})}/></div>
 {err&&<p role="alert" className="banner banner-error">{err}</p>}<button className="btn" disabled={busy||v.closureDays-v.reminderDays<2}>Save closure settings</button></form>
}
function TemplateForm({initial,reload}:{initial:Template;reload:()=>void}){
 const [label,setLabel]=useState(initial.label),[busy,setBusy]=useState(false),[err,setErr]=useState('')
 async function save(){setBusy(true);setErr('');try{await apiFetch(base+'/templates/'+initial.eventType,{method:'PUT',body:{label,version:initial.version}});reload()}catch(e){setErr(e instanceof Error?e.message:'Unable to save.')}finally{setBusy(false)}}
 return <form className="workflow-actions" onSubmit={e=>{e.preventDefault();void save()}}><div className="field"><label htmlFor={initial.eventType}>{initial.eventType.replaceAll('_',' ')}</label><input id={initial.eventType} required maxLength={100} value={label} onChange={e=>setLabel(e.target.value)}/></div><p className="mini">Preview: {label} — CSP-2026-XXXXXXXX</p>{err&&<p role="alert" className="banner banner-error">{err}</p>}<button className="btn2" disabled={busy||!label.trim()||label===initial.label}>Save template</button></form>
}
