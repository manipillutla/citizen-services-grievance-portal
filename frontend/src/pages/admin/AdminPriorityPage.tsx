import { useState } from 'react'
import { Link } from 'react-router-dom'
import { apiFetch } from '../../api/http'
import PageHeader from '../../components/PageHeader'
import { useLoad } from '../../forms/useLoad'
type Priority='LOW'|'NORMAL'|'HIGH'|'URGENT'
type Policy={id:string;code:string;name:string;defaultPriority:Priority;maxPriority:Priority;version:number;safetyRiskUplift:number;multipleLocationsUplift:number;facilityOutageUplift:number}
const priorities:Priority[]=['LOW','NORMAL','HIGH','URGENT']
const getPolicies=()=>apiFetch<Policy[]>('/api/v1/admin/priority-policies/config')
export default function AdminPriorityPage(){
 const {state,reload}=useLoad(getPolicies)
 const [notice,setNotice]=useState('')
 return <><PageHeader eyebrow="Administration" title="Intake priority policies" subtitle="Set the base priority, answer modifiers and maximum level for future submissions."/>
 <Link className="btn2" to="/admin/sla">Back to SLA configuration</Link>
 {notice&&<p role="status" className="banner banner-success">{notice}</p>}
 {state.status==='loading'&&<p role="status">Loading policies…</p>}
 {state.status==='error'&&<p role="alert" className="banner banner-error">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&<div className="sla-grid">{state.data.map(p=><PolicyEditor key={p.id+p.version} policy={p} saved={()=>{setNotice('Policy saved. Existing complaint priorities are unchanged.');reload()}}/>)}</div>}</>
}
function PolicyEditor({policy,saved}:{policy:Policy;saved:()=>void}){
 const [draft,setDraft]=useState(policy)
 const [busy,setBusy]=useState(false),[error,setError]=useState('')
 async function submit(){if(busy)return;setBusy(true);setError('')
 try{const {version,defaultPriority,maxPriority,safetyRiskUplift,multipleLocationsUplift,facilityOutageUplift}=draft
 await apiFetch('/api/v1/admin/priority-policies/config/'+policy.id,{method:'PUT',body:{version,defaultPriority,maxPriority,safetyRiskUplift,multipleLocationsUplift,facilityOutageUplift}});saved()}catch(e){setError(e instanceof Error?e.message:'Save failed.')}finally{setBusy(false)}}
 return <section className="card"><h2 className="section">{policy.name} · v{policy.version}</h2><form onSubmit={e=>{e.preventDefault();void submit()}}>
 {(['defaultPriority','maxPriority'] as const).map(k=><div className="field" key={k}><label htmlFor={policy.id+k}>{k==='defaultPriority'?'Base priority':'Maximum priority'}</label><select id={policy.id+k} value={draft[k]} onChange={e=>setDraft({...draft,[k]:e.target.value as Priority})}>{priorities.map(p=><option key={p}>{p}</option>)}</select></div>)}
 {([['safetyRiskUplift','Immediate safety risk'],['multipleLocationsUplift','Several affected locations'],['facilityOutageUplift','Essential facility outage']] as const).map(([k,label])=><div className="field" key={k}><label htmlFor={policy.id+k}>{label} (+levels)</label><input id={policy.id+k} type="number" required min={0} max={3} value={draft[k]} onChange={e=>setDraft({...draft,[k]:Number(e.target.value)})}/></div>)}
 {error&&<p role="alert" className="banner banner-error">{error}</p>}<button className="btn" disabled={busy||priorities.indexOf(draft.maxPriority)<priorities.indexOf(draft.defaultPriority)}>{busy?'Saving…':'Save policy'}</button>
 </form></section>
}
