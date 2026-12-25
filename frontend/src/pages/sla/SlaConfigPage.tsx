import { Link } from 'react-router-dom'
import { useRef, useState } from 'react'
import { saveSlaCalendar,saveSlaPolicy,slaConfig,type CalendarConfig,type Policy,type SlaConfiguration } from '../../api/sla'
import { useLoad } from '../../forms/useLoad'
import PageHeader from '../../components/PageHeader'

export default function SlaConfigPage(){
  const {state,reload}=useLoad(slaConfig)
  const [notice,setNotice]=useState('')
  return <>
    <PageHeader eyebrow="Administration" title="SLA policies" subtitle="Configure demonstration service targets and the default working calendar."/>
    <Link className="btn2" to="/admin/priority">Configure intake priority policies</Link>
    <p className="banner">Changes apply to newly tracked complaints only. Existing complaint policy and calendar snapshots remain unchanged.</p>
    {notice&&<p role="status" className="banner banner-success">{notice}</p>}
    {state.status==='loading'&&<p role="status">Loading SLA configuration…</p>}
    {state.status==='error'&&<div className="card"><p role="alert" className="banner banner-error">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></div>}
    {state.status==='ready'&&<ConfigForms key={state.data.calendar.version+'-'+state.data.policies.map(p=>p.version).join('-')} config={state.data} onSaved={()=>{setNotice('Configuration saved. Existing tracked complaints are unchanged.');reload()}}/>}
  </>
}
function ConfigForms({config,onSaved}:{config:SlaConfiguration;onSaved:()=>void}){
  return <>
    <div className="sla-grid">{config.policies.map(p=><PolicyForm key={p.id} policy={p} onSaved={onSaved}/>)}</div>
    <CalendarForm calendar={config.calendar} onSaved={onSaved}/>
  </>
}
function PolicyForm({policy,onSaved}:{policy:Policy;onSaved:()=>void}){
  const [draft,setDraft]=useState(policy)
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  const running=useRef(false)
  const number=(key:'responseMinutes'|'resolutionMinutes'|'warningPercent'|'level2Percent',label:string,min:number,max:number)=><div className="field"><label htmlFor={policy.id+key}>{label}</label><input id={policy.id+key} type="number" required min={min} max={max} value={draft[key]||''} onChange={e=>setDraft({...draft,[key]:Number(e.target.value)})}/></div>
  async function save(){if(running.current)return;running.current=true;setBusy(true);setError('')
    try{await saveSlaPolicy(draft);onSaved()}catch(e){setError(e instanceof Error?e.message:'Save failed.')}finally{running.current=false;setBusy(false)}
  }
  return <section className="card"><h2 className="section">{policy.priority} · v{policy.version}</h2><form onSubmit={e=>{e.preventDefault();void save()}}>
    {number('responseMinutes','First response (business minutes)',1,86400)}{number('resolutionMinutes','Resolution (business minutes)',1,86400)}
    {number('warningPercent','Warning threshold (%)',1,99)}{number('level2Percent','Level 2 threshold (%)',101,500)}
    <label className="sla-check"><input type="checkbox" checked={draft.pauseOnWaiting} onChange={e=>setDraft({...draft,pauseOnWaiting:e.target.checked})}/>Pause resolution while waiting for citizen</label>
    {error&&<p role="alert" className="banner banner-error">{error}</p>}<button className="btn" disabled={busy}>{busy?'Saving…':'Save '+policy.priority+' policy'}</button>
  </form></section>
}
const weekdays=['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday']
function CalendarForm({calendar,onSaved}:{calendar:CalendarConfig;onSaved:()=>void}){
  const [draft,setDraft]=useState({...calendar,opening:calendar.opening.slice(0,5),closing:calendar.closing.slice(0,5)})
  const [newHoliday,setHoliday]=useState('')
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  const running=useRef(false)
  function toggle(day:number){setDraft(v=>({...v,workingDays:v.workingDays.includes(day)?v.workingDays.filter(x=>x!==day):[...v.workingDays,day]}))}
  async function save(){if(running.current)return;running.current=true;setBusy(true);setError('')
    try{await saveSlaCalendar(draft);onSaved()}catch(e){setError(e instanceof Error?e.message:'Save failed.')}finally{running.current=false;setBusy(false)}
  }
  return <section className="card workflow-actions"><h2 className="section">Default working calendar · v{calendar.version}</h2><form onSubmit={e=>{e.preventDefault();void save()}}>
    <div className="sla-grid"><div className="field"><label htmlFor="calendar-zone">IANA time zone</label><input required id="calendar-zone" value={draft.zone} onChange={e=>setDraft({...draft,zone:e.target.value})}/></div>
      <div className="field"><label htmlFor="calendar-open">Opening time</label><input required id="calendar-open" type="time" value={draft.opening} onChange={e=>setDraft({...draft,opening:e.target.value})}/></div>
      <div className="field"><label htmlFor="calendar-close">Closing time</label><input required id="calendar-close" type="time" value={draft.closing} onChange={e=>setDraft({...draft,closing:e.target.value})}/></div></div>
    <fieldset><legend>Working days</legend><div className="sla-weekdays">{weekdays.map((day,i)=><label key={day} className="sla-check"><input type="checkbox" checked={draft.workingDays.includes(i+1)} onChange={()=>toggle(i+1)}/>{day}</label>)}</div></fieldset>
    <h3>Demo holidays</h3><div className="filter-toolbar"><div className="field"><label htmlFor="calendar-holiday">Holiday date</label><input id="calendar-holiday" type="date" value={newHoliday} onChange={e=>setHoliday(e.target.value)}/></div><button type="button" className="btn2" disabled={!newHoliday||draft.holidays.includes(newHoliday)||draft.holidays.length>=366} onClick={()=>{setDraft({...draft,holidays:[...draft.holidays,newHoliday].sort()});setHoliday('')}}>Add date</button></div>
    <ul className="sla-holidays">{draft.holidays.map(day=><li key={day}>{day}<button type="button" className="btn2 btn-sm" aria-label={'Remove holiday '+day} onClick={()=>setDraft({...draft,holidays:draft.holidays.filter(d=>d!==day)})}>Remove</button></li>)}</ul>
    {error&&<p role="alert" className="banner banner-error">{error}</p>}<button className="btn" disabled={busy||!draft.workingDays.length||draft.opening>=draft.closing}>{busy?'Saving…':'Save calendar'}</button>
  </form></section>
}
