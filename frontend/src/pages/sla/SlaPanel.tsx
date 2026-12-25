import { useCallback, useRef, useState } from 'react'
import { changePriority, complaintSla, escalateSla, type SlaState } from '../../api/sla'
import type { ComplaintDetail, ComplaintView } from '../../api/workflow'
import { useLoad } from '../../forms/useLoad'
import Modal from '../../components/Modal'
import { ApiError } from '../../api/errors'

export const SLA_LABEL: Record<SlaState,string> = { ON_TRACK: 'On track', APPROACHING: 'Approaching deadline', BREACHED: 'Breached', PAUSED: 'Paused', MET: 'Met', STOPPED: 'Stopped' }
export function SlaBadge({ value }: { value: SlaState }) {
  return <span className={'sla-badge sla-' + value.toLowerCase()}>{SLA_LABEL[value] ?? value}</span>
}
export function formatDeadline(value?: string, zone = 'Asia/Kolkata') {
  if (!value) return '—'
  return new Date(value).toLocaleString('en-IN', { timeZone: zone, dateStyle: 'medium', timeStyle: 'short' })
}
function duration(seconds: number) {
  const minutes = Math.floor(seconds/60)
  return `${Math.floor(minutes/60)}h ${minutes%60}m`
}
export default function SlaPanel({ detail, view, onSaved, onRefresh }: { detail: ComplaintDetail; view: ComplaintView; onSaved: (message: string) => void; onRefresh: () => void }) {
  const [open, setOpen] = useState(false)
  return <section className="card workflow-actions">
    <div className="sla-panel-heading"><h2 className="section">Service timelines</h2><button type="button" className="btn2" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? 'Hide SLA details' : 'View SLA details'}</button></div>
    {open && <SlaDetails detail={detail} view={view} onSaved={onSaved} onRefresh={onRefresh} />}
  </section>
}
function SlaDetails({ detail, view, onSaved, onRefresh }: { detail: ComplaintDetail; view: ComplaintView; onSaved: (message: string) => void; onRefresh: () => void }) {
  const c = detail.complaint
  const loader = useCallback(() => complaintSla(c.id, view), [c.id, view])
  const { state, reload } = useLoad(loader)
  const [action, setAction] = useState<'priority'|'escalate'|null>(null)
  if (state.status === 'loading') return <p role="status">Loading service timelines…</p>
  if (state.status === 'error') return <><p className="banner banner-error" role="alert">{state.message}</p><button className="btn2" onClick={reload}>Try again</button></>
  const sla = state.data
  if (!sla) return <p className="muted">No SLA cycle exists yet. Older completed complaints have no measured SLA; existing active complaints are initialized by the monitor.</p>
  const canEdit = view === 'MANAGER' && !sla.stoppedAt
  return <>
    <p className="muted">Cycle {sla.cycle} · {sla.timeZone} · Demonstration targets, not official service guarantees.</p>
    {sla.legacy && <p className="banner">This complaint was created before SLA tracking. Measurement starts from the upgrade baseline, not the original submission.</p>}
    <div className="sla-grid">
      <div className="sla-clock"><h3>First response</h3><SlaBadge value={sla.responseState} /><div className="kv"><span>Target</span><b>{duration(sla.responseTargetMinutes*60)} business time</b></div><div className="kv"><span>Due</span><b>{formatDeadline(sla.responseDueAt, sla.timeZone)}</b></div><div className="kv"><span>Elapsed</span><b>{duration(sla.responseElapsedSeconds)}</b></div>{sla.firstResponseAt && <p className="mini">Recorded {formatDeadline(sla.firstResponseAt,sla.timeZone)}</p>}</div>
      <div className="sla-clock"><h3>Resolution</h3><SlaBadge value={sla.resolutionState} /><div className="kv"><span>Target</span><b>{duration(sla.resolutionTargetMinutes*60)} business time</b></div><div className="kv"><span>Due</span><b>{sla.resolutionDueAt ? formatDeadline(sla.resolutionDueAt,sla.timeZone) : 'Paused — due date recalculated on resume'}</b></div><div className="kv"><span>Elapsed</span><b>{duration(sla.resolutionElapsedSeconds)}</b></div>{sla.stoppedAt && <p className="mini">Stopped {formatDeadline(sla.stoppedAt,sla.timeZone)}</p>}</div>
    </div>
    {view !== 'CITIZEN' && <><div className="kv"><span>Escalation level</span><b>{sla.escalationLevel}</b></div><div className="kv"><span>Frozen policy version</span><b>{sla.policyVersion}</b></div>
      {sla.pauses.length > 0 && <details><summary>Pause history ({sla.pauses.length})</summary><ul>{sla.pauses.map((p,i) => <li key={p.startedAt+i}>{formatDeadline(p.startedAt,sla.timeZone)} — {p.endedAt ? formatDeadline(p.endedAt,sla.timeZone) : 'Still paused'} · {p.reason.replaceAll('_',' ')}</li>)}</ul></details>}
      {sla.escalations.length > 0 && <details><summary>Escalation history ({sla.escalations.length})</summary><ul>{sla.escalations.map(e => <li key={e.level}>Level {e.level} · {e.trigger} · {e.reason} · {formatDeadline(e.at,sla.timeZone)}</li>)}</ul></details>}
    </>}
    <div className="form-actions"><button className="btn2" onClick={reload}>Refresh SLA</button>{canEdit && <button className="btn2" onClick={() => setAction('priority')}>Change priority</button>}{canEdit && sla.escalationLevel < 2 && <button className="btn2" onClick={() => setAction('escalate')}>Escalate complaint</button>}</div>
    {action && <SlaAction detail={detail} action={action} level={sla.escalationLevel} onClose={() => setAction(null)} onSaved={onSaved} onRefresh={onRefresh} />}
  </>
}
function SlaAction({detail,action,level,onClose,onSaved,onRefresh}: {detail:ComplaintDetail;action:'priority'|'escalate';level:number;onClose:()=>void;onSaved:(s:string)=>void;onRefresh:()=>void}) {
  const c=detail.complaint
  const [priority,setPriority]=useState(c.priority)
  const [reason,setReason]=useState('')
  const [busy,setBusy]=useState(false)
  const running=useRef(false)
  const [error,setError]=useState('')
  const [conflict,setConflict]=useState(false)
  async function save() {
    if(running.current || !reason.trim()) return
    running.current=true;setBusy(true);setError('')
    try {
      if(action==='priority') await changePriority(c.id,c.version,priority,reason.trim())
      else await escalateSla(c.id,c.version,reason.trim())
      onSaved(action==='priority'?'Priority changed and SLA recalculated.':'Complaint escalated.')
    } catch(e) {setError(e instanceof Error?e.message:'Operation failed.');setConflict(e instanceof ApiError&&e.status===409)}
    finally {running.current=false;setBusy(false)}
  }
  return <Modal title={action==='priority'?'Change priority':'Escalate complaint'} onClose={()=>{if(!busy)onClose()}}>
    <form onSubmit={e=>{e.preventDefault();void save()}}>
      {action==='priority'?<><p className="muted">The original clock start is retained. New deadlines use the complaint's frozen policy for the selected priority.</p><div className="field"><label htmlFor="sla-priority">New priority</label><select id="sla-priority" value={priority} onChange={e=>setPriority(e.target.value)}>{['LOW','NORMAL','HIGH','URGENT'].map(p=><option key={p}>{p}</option>)}</select></div></>:<p>Raise escalation from level {level} to level {level+1}. Complaint status is unchanged.</p>}
      <div className="field"><label htmlFor="sla-reason">Reason (required)</label><textarea id="sla-reason" required maxLength={500} value={reason} onChange={e=>setReason(e.target.value)}/></div>
      {error&&<p role="alert" className="banner banner-error">{error}</p>}
      <div className="form-actions"><button className="btn" disabled={busy||conflict||!reason.trim()||(action==='priority'&&priority===c.priority)}> {busy?'Saving…':action==='priority'?'Save priority':'Confirm escalation'}</button>{conflict&&<button type="button" className="btn2" onClick={onRefresh}>Refresh complaint</button>}<button type="button" className="btn2" onClick={onClose} disabled={busy}>Cancel</button></div>
    </form>
  </Modal>
}
