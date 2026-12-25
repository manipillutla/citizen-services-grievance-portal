import ClosurePanel from './ClosurePanel'
import { listDepartments } from '../../api/admin'
import { apiFetch } from '../../api/http'
import AttachmentPanel from '../attachment/AttachmentPanel'
import { useCallback, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { assignComplaint, complaintDetail, complaintHistory, eligibleOfficers, queuePath, resolveComplaint, transitionComplaint, type ComplaintDetail, type ComplaintView } from '../../api/workflow'
import CommunicationPanel from './CommunicationPanel'
import SlaPanel from '../sla/SlaPanel'
import { rejectComplaint, reopenComplaint, requestClarification, respondClarification } from '../../api/workflow'
import { ApiError } from '../../api/errors'
import { useAuth } from '../../auth/AuthContext'
import PageHeader from '../../components/PageHeader'
import Modal from '../../components/Modal'
import { useLoad } from '../../forms/useLoad'
import { STATUS_LABEL } from '../complaint/wizard'
import { dateLabel, PRIORITY_LABEL, StatusPill } from './ComplaintQueuePage'

export default function ComplaintDetailPage({ view }: { view: ComplaintView }) {
  const { id } = useParams()
  return id ? <ComplaintWorkspace key={view + id} id={id} view={view} /> : <p role="alert">Complaint not found.</p>
}
function ComplaintWorkspace({ id, view }: { id: string; view: ComplaintView }) {
  const { user } = useAuth()
  const [notice, setNotice] = useState('')
  const [refresh, setRefresh] = useState(0)
  const loader = useCallback(async () => {
    const [detail, history] = await Promise.all([complaintDetail(id, view), complaintHistory(id, view)])
    return { detail, history }
  }, [id, view])
  return <>
    <p><Link to={queuePath(view)}>← Back to complaints</Link></p>
    {notice && <p role="status" className="banner banner-success">{notice}</p>}
    <WorkspaceContent key={refresh} loader={loader} view={view} department={user?.department?.id}
      onSaved={message => { setNotice(message); setRefresh(n => n + 1) }}
      onRefresh={() => { setNotice(''); setRefresh(n => n + 1) }} />
  </>
}
type Loaded = { detail: ComplaintDetail; history: Awaited<ReturnType<typeof complaintHistory>> }
function WorkspaceContent({ loader, view, department, onSaved, onRefresh }: { loader: () => Promise<Loaded>; view: ComplaintView; department?: string; onSaved: (message: string) => void; onRefresh: () => void }) {
  const { state, reload } = useLoad(loader)
  if (state.status === 'loading') return <p role="status">Loading complaint…</p>
  if (state.status === 'error') return <div className="card"><p className="banner banner-error" role="alert">{state.message}</p><button className="btn2" onClick={reload}>Try again</button></div>
  const { detail, history } = state.data
  const c = detail.complaint
  return <>
    <PageHeader eyebrow={c.referenceNumber} title={c.title} subtitle={c.departmentName} actions={<StatusPill status={c.status} />} />
    <div className="row workflow-detail">
      <section className="card">
        <h2 className="section">Complaint information</h2>
        <p className="workflow-text">{detail.description}</p>
        <div className="kv"><span>Category</span><b>{c.categoryName} › {detail.subcategoryName}</b></div>
        <div className="kv"><span>Location</span><b>{detail.serviceLocation}</b></div>
        <div className="kv"><span>Submitted</span><b>{dateLabel(c.submittedAt)}</b></div>
        <div className="kv"><span>Last updated</span><b>{dateLabel(c.updatedAt)}</b></div>
        {view !== 'CITIZEN' && <div className="kv"><span>Priority</span><b>{PRIORITY_LABEL[c.priority] ?? c.priority}</b></div>}
        {view !== 'CITIZEN' && detail.priorityReason && <p className="muted">{detail.priorityReason}</p>}
        {view !== 'CITIZEN' && <div className="kv"><span>Assigned officer</span><b>{c.assigneeEmail ?? 'Unassigned'}</b></div>}
        {detail.resolutionSummary && <div className="workflow-resolution"><h2 className="section">Resolution</h2><p className="workflow-text">{detail.resolutionSummary}</p><b>Action taken</b><p className="workflow-text">{detail.resolutionAction}</p><p className="muted">Resolved {dateLabel(detail.resolvedAt)}</p></div>}
      </section>
      <section className="card"><h2 className="section">Status timeline</h2>
        {history.length === 0 ? <p className="muted">No status updates yet.</p> : <ol className="workflow-timeline">{history.map((h, i) => <li key={h.createdAt + i}>
          <b>{STATUS_LABEL[h.toStatus] ?? h.toStatus}</b><div className="mini">{dateLabel(h.createdAt)}</div>{h.publicNote && <p className="workflow-text">{h.publicNote}</p>}
        </li>)}</ol>}
      </section>
    </div>
    <AttachmentPanel id={c.id} view={view} active={!["RESOLVED","CLOSED","REJECTED"].includes(c.status)} />
    {c.status==='RESOLVED'&&<ClosurePanel key={c.version} id={c.id} view={view}/>}
    <SlaPanel detail={detail} view={view} onSaved={onSaved} onRefresh={onRefresh} />
    <CommunicationPanel detail={detail} view={view} onSaved={onSaved} />
    <WorkflowActions detail={detail} view={view} department={view === 'SUPER_ADMIN' ? c.departmentId : department} onSaved={onSaved} onRefresh={onRefresh} />
  </>
}

function WorkflowActions({ detail, view, department, onSaved, onRefresh }: { detail: ComplaintDetail; view: ComplaintView; department?: string; onSaved: (message: string) => void; onRefresh: () => void }) {
  const c = detail.complaint
  const [action, setAction] = useState<'assign' | 'start' | 'resolve' | 'close' | 'clarify' | 'reply' | 'resume' | 'reject' | 'reopen' | 'reroute' | null>(null)
  const canAssign = (view === 'MANAGER' || view === 'SUPER_ADMIN') && department && ['UNDER_REVIEW', 'REOPENED', 'ASSIGNED', 'IN_PROGRESS'].includes(c.status)
  const canReroute = view === "SUPER_ADMIN" && ["UNDER_REVIEW","REOPENED","ASSIGNED","IN_PROGRESS"].includes(c.status)
  const canStart = view === 'OFFICER' && c.status === 'ASSIGNED'
  const canResolve = view === 'OFFICER' && c.status === 'IN_PROGRESS'
  const canClose = view !== 'OFFICER' && c.status === 'RESOLVED'
  const canClarify = (view === 'MANAGER' && c.status === 'UNDER_REVIEW') || (view === 'OFFICER' && ['ASSIGNED', 'IN_PROGRESS'].includes(c.status))
  const canReply = view === 'CITIZEN' && c.status === 'WAITING_FOR_CITIZEN'
  const canResume = (view === 'OFFICER' || view === 'MANAGER') && c.status === 'WAITING_FOR_CITIZEN'
  const canReject = (view === 'MANAGER' && c.status === 'UNDER_REVIEW') || (view === 'OFFICER' && c.status === 'IN_PROGRESS')
  const canReopen = ['CLOSED', 'RESOLVED'].includes(c.status) && (view === 'MANAGER' || view === 'SUPER_ADMIN' ||
    (view === 'CITIZEN' && !!detail.resolvedAt && Date.now() <= Date.parse(detail.resolvedAt) + 14 * 86400000 && (detail.citizenReopenCount ?? 0) < 2))
  const reassign = ['ASSIGNED', 'IN_PROGRESS'].includes(c.status)
  return <>
    <section className="card workflow-actions">
      <h2 className="section">Available actions</h2>
      <div className="form-actions">
        {canAssign && <button className="btn" onClick={() => setAction('assign')}>{reassign ? 'Reassign complaint' : 'Assign complaint'}</button>}
        {canReroute && <button className="btn2" onClick={()=>setAction("reroute")}>Transfer department</button>}
        {canStart && <button className="btn" onClick={() => setAction('start')}>Start work</button>}
        {canResolve && <button className="btn" onClick={() => setAction('resolve')}>Resolve complaint</button>}
        {canClose && <button className="btn" onClick={() => setAction('close')}>{view === 'CITIZEN' ? 'Confirm resolution' : 'Close complaint'}</button>}
        {canClarify && <button className="btn2" onClick={() => setAction('clarify')}>Request clarification</button>}
        {canReply && <button className="btn" onClick={() => setAction('reply')}>Reply to clarification</button>}
        {canResume && <button className="btn2" onClick={() => setAction('resume')}>Resume work</button>}
        {canReject && <button className="btn2" onClick={() => setAction('reject')}>Reject complaint</button>}
        {canReopen && <button className="btn2" onClick={() => setAction('reopen')}>Reopen complaint</button>}
        <button className="btn2" onClick={onRefresh}>Refresh</button>
      </div>
      {view === 'CITIZEN' && ['RESOLVED','CLOSED'].includes(c.status) && !canReopen && <p className="muted">Reopening is no longer available: citizens can reopen up to twice within 14 days of resolution. You may submit a new complaint and reference this one.</p>}
      {!canAssign && !canReroute && !canStart && !canResolve && !canClose && !canClarify && !canReply && !canResume && !canReject && !canReopen && <p className="muted">No workflow action is currently available for this status and role.</p>}
    </section>
    {action === "reroute" && <RerouteDialog detail={detail} onClose={()=>setAction(null)} onSaved={onSaved} onRefresh={onRefresh}/>}
    {action === 'assign' && department && <AssignmentDialog detail={detail} view={view} department={department} reassign={reassign} onClose={() => setAction(null)} onSaved={onSaved} onRefresh={onRefresh} />}
    {(action === 'start' || action === 'resolve' || action === 'close') && <StatusDialog detail={detail} action={action} view={view} onClose={() => setAction(null)} onSaved={onSaved} onRefresh={onRefresh} />}
    {(action === 'clarify' || action === 'reply' || action === 'resume' || action === 'reject' || action === 'reopen') && <FollowUpDialog detail={detail} view={view} action={action} onClose={() => setAction(null)} onSaved={onSaved} onRefresh={onRefresh} />}
  </>
}

function useMutation(onSaved: (message: string) => void) {
  const [busy, setBusy] = useState(false)
  const running = useRef(false)
  const [error, setError] = useState('')
  const [conflict, setConflict] = useState(false)
  async function run(operation: () => Promise<unknown>, message: string) {
    if (running.current) return
    running.current = true
    setBusy(true); setError(''); setConflict(false)
    try { await operation(); onSaved(message) }
    catch (e) { setError(e instanceof Error ? e.message : 'The request failed.'); setConflict(e instanceof ApiError && e.status === 409) }
    finally { running.current = false; setBusy(false) }
  }
  return { busy, error, conflict, run }
}
function AssignmentDialog({ detail, view, department, reassign, onClose, onSaved, onRefresh }: { detail: ComplaintDetail; view: ComplaintView; department: string; reassign: boolean; onClose: () => void; onSaved: (message: string) => void; onRefresh: () => void }) {
  const [officerId, setOfficer] = useState('')
  const [reason, setReason] = useState('')
  const loader = useCallback(() => eligibleOfficers(department, view), [department, view])
  const { state, reload } = useLoad(loader)
  const m = useMutation(onSaved)
  const c = detail.complaint
  const needsReason = reassign || view === 'SUPER_ADMIN'
  return <Modal title={reassign ? 'Reassign complaint' : 'Assign complaint'} onClose={() => { if (!m.busy) onClose() }}>
    {state.status === 'loading' && <p role="status">Loading officers…</p>}
    {state.status === 'error' && <><p role="alert" className="banner banner-error">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></>}
    {state.status === 'ready' && <form onSubmit={e => { e.preventDefault(); void m.run(() => assignComplaint(c.id, officerId, c.version, reason.trim(), view), 'Assignment saved.') }}>
      <div className="field"><label htmlFor="assignment-officer">Officer</label><select id="assignment-officer" value={officerId} onChange={e => setOfficer(e.target.value)} required disabled={m.busy}><option value="">Select an officer</option>{state.data.filter(o => !reassign || o.id !== c.assigneeId).map(o => <option key={o.id} value={o.id}>{o.email}</option>)}</select></div>
      {!state.data.some(o => !reassign || o.id !== c.assigneeId) && <p className="muted">No eligible officers are available.</p>}
      <div className="field"><label htmlFor="assignment-reason">Reason {needsReason ? '(required)' : '(optional)'}</label><textarea id="assignment-reason" value={reason} onChange={e => setReason(e.target.value)} maxLength={500} required={needsReason} disabled={m.busy} /></div>
      {m.error && <p className="banner banner-error" role="alert">{m.error}</p>}
      <div className="form-actions"><button className="btn" type="submit" disabled={m.busy || !officerId || (needsReason && !reason.trim()) || m.conflict}>{m.busy ? 'Saving…' : 'Save assignment'}</button>{m.conflict && <button className="btn2" type="button" onClick={onRefresh}>Refresh complaint</button>}<button className="btn2" type="button" disabled={m.busy} onClick={onClose}>Cancel</button></div>
    </form>}
  </Modal>
}
function StatusDialog({ detail, view, action, onClose, onSaved, onRefresh }: { detail: ComplaintDetail; view: ComplaintView; action: 'start' | 'resolve' | 'close'; onClose: () => void; onSaved: (message: string) => void; onRefresh: () => void }) {
  const [summary, setSummary] = useState('')
  const [taken, setTaken] = useState('')
  const m = useMutation(onSaved)
  const c = detail.complaint
  const title = action === 'start' ? 'Start work' : action === 'resolve' ? 'Resolve complaint' : 'Confirm resolution'
  return <Modal title={title} onClose={() => { if (!m.busy) onClose() }}>
    <form onSubmit={e => {
      e.preventDefault()
      void m.run(() => action === 'resolve' ? resolveComplaint(c.id, c.version, summary.trim(), taken.trim()) :
        transitionComplaint(c.id, view, c.version, action === 'start' ? 'IN_PROGRESS' : 'CLOSED', summary.trim() || undefined),
        action === 'start' ? 'Work started.' : action === 'resolve' ? 'Complaint marked resolved.' : 'Complaint closed.')
    }}>
      <p className="muted">{action === 'start' ? 'The complaint will move to In progress.' : action === 'close' ? 'Confirm that the reported issue has been resolved. The complaint will be closed.' : 'Describe the completed work. Both fields will be visible to the citizen.'}</p>
      {(action !== 'close' || view !== 'CITIZEN') && <div className="field"><label htmlFor="workflow-summary">{action === 'resolve' ? 'Resolution summary' : action === 'close' ? 'Closing reason (required)' : 'Citizen-visible note (optional)'}</label><textarea id="workflow-summary" maxLength={500} value={summary} onChange={e => setSummary(e.target.value)} required={action === 'resolve' || (action === 'close' && view !== 'CITIZEN')} disabled={m.busy} /></div>}
      {action === 'resolve' && <div className="field"><label htmlFor="workflow-action">Action taken</label><textarea id="workflow-action" maxLength={1000} value={taken} onChange={e => setTaken(e.target.value)} required disabled={m.busy} /></div>}
      {m.error && <p role="alert" className="banner banner-error">{m.error}</p>}
      <div className="form-actions"><button className="btn" type="submit" disabled={m.busy || m.conflict || (action === 'resolve' && (!summary.trim() || !taken.trim())) || (action === 'close' && view !== 'CITIZEN' && !summary.trim())}>{m.busy ? 'Saving…' : title}</button>{m.conflict && <button className="btn2" type="button" onClick={onRefresh}>Refresh complaint</button>}<button className="btn2" type="button" disabled={m.busy} onClick={onClose}>Cancel</button></div>
    </form>
  </Modal>
}

function FollowUpDialog({ detail, view, action, onClose, onSaved, onRefresh }: { detail: ComplaintDetail; view: ComplaintView; action: 'clarify' | 'reply' | 'resume' | 'reject' | 'reopen'; onClose: () => void; onSaved: (message: string) => void; onRefresh: () => void }) {
  const [body, setBody] = useState('')
  const [dueDate, setDueDate] = useState('')
  const [code, setCode] = useState('')
  const m = useMutation(onSaved)
  const c = detail.complaint
  const titles = { clarify: 'Request clarification', reply: 'Reply to clarification', resume: 'Resume work', reject: 'Reject complaint', reopen: 'Reopen complaint' }
  const longText = ['clarify', 'reply', 'resume'].includes(action)
  return <Modal title={titles[action]} onClose={() => { if (!m.busy) onClose() }}>
    <form onSubmit={e => {
      e.preventDefault()
      const value = body.trim()
      if (!value) return
      void m.run(() => action === 'clarify' ? requestClarification(c.id, view, c.version, value, dueDate || undefined)
        : action === 'reply' || action === 'resume' ? respondClarification(c.id, view, c.version, value)
        : action === 'reject' ? rejectComplaint(c.id, view, c.version, code, value)
        : reopenComplaint(c.id, view, c.version, value), titles[action] + ' saved.')
    }}>
      <p className="muted">{action === 'reopen' ? 'A new resolution cycle will begin and the complaint will return to the department for assignment.' : action === 'reject' ? 'Rejection is terminal. The explanation is visible to the citizen.' : action === 'clarify' ? 'The complaint will wait for a citizen reply. The question is visible to the citizen.' : 'Your response is visible to the citizen. The complaint will return to its previous work status.'}</p>
      {action === 'reject' && <div className="field"><label htmlFor="rejection-code">Reason category</label><select id="rejection-code" required value={code} onChange={e => setCode(e.target.value)} disabled={m.busy}><option value="">Choose reason</option>{['OUTSIDE_JURISDICTION','DUPLICATE','INSUFFICIENT_INFORMATION','INVALID_COMPLAINT','OTHER'].map(v => <option key={v} value={v}>{v.replaceAll('_',' ').toLowerCase()}</option>)}</select></div>}
      <div className="field"><label htmlFor="follow-up-body">{action === 'clarify' ? 'Question for citizen' : action === 'reply' ? 'Clarification response' : 'Citizen-visible reason'}</label><textarea id="follow-up-body" required rows={4} maxLength={longText ? 2000 : 500} value={body} onChange={e => setBody(e.target.value)} disabled={m.busy} /></div>
      {action === 'clarify' && <div className="field"><label htmlFor="clarification-date">Response due date (optional)</label><input id="clarification-date" type="date" value={dueDate} onChange={e => setDueDate(e.target.value)} disabled={m.busy} /></div>}
      {m.error && <p role="alert" className="banner banner-error">{m.error}</p>}
      <div className="form-actions"><button className="btn" type="submit" disabled={m.busy || m.conflict || !body.trim() || (action === 'reject' && !code)}>{m.busy ? 'Saving…' : titles[action]}</button>{m.conflict && <button className="btn2" type="button" onClick={onRefresh}>Refresh complaint</button>}<button className="btn2" type="button" onClick={onClose} disabled={m.busy}>Cancel</button></div>
    </form>
  </Modal>
}

function RerouteDialog({detail,onClose,onSaved,onRefresh}:{detail:ComplaintDetail;onClose:()=>void;onSaved:(message:string)=>void;onRefresh:()=>void}){
 const {state}=useLoad(listDepartments)
 const [target,setTarget]=useState(''),[reason,setReason]=useState('')
 const m=useMutation(onSaved)
 const c=detail.complaint
 return <Modal title="Transfer complaint to another department" onClose={()=>{if(!m.busy)onClose()}}>
 <p className="muted">The existing officer assignment will end and the complaint returns to review. The original SLA cycle and deadlines are retained.</p>
 <form onSubmit={e=>{e.preventDefault();void m.run(()=>apiFetch('/api/v1/complaints/'+c.id+'/reroute',{method:'POST',body:{version:c.version,departmentId:target,reason:reason.trim()}}),'Complaint transferred.')}}>
 <div className="field"><label htmlFor="reroute-target">Department</label><select id="reroute-target" required value={target} onChange={e=>setTarget(e.target.value)}><option value="">Select department</option>{state.status==='ready'&&state.data.filter(d=>d.active&&d.id!==c.departmentId).map(d=><option key={d.id} value={d.id}>{d.name}</option>)}</select></div>
 <div className="field"><label htmlFor="reroute-reason">Reason</label><textarea id="reroute-reason" required maxLength={500} value={reason} onChange={e=>setReason(e.target.value)}/></div>
 {m.error&&<p className="banner banner-error" role="alert">{m.error}</p>}
 <div className="form-actions"><button className="btn" disabled={m.busy||m.conflict||!target||!reason.trim()}>Confirm transfer</button>{m.conflict&&<button type="button" className="btn2" onClick={onRefresh}>Refresh</button>}<button type="button" className="btn2" disabled={m.busy} onClick={onClose}>Cancel</button></div>
 </form></Modal>
}
