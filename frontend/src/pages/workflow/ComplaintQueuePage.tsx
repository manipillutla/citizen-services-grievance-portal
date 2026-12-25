import { EmptyState, Pagination } from '../../components/ListControls'
import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchCatalogue } from '../../api/catalogue'
import { queue, queuePath, type ComplaintView, type QueueFilters } from '../../api/workflow'
import { useAuth } from '../../auth/AuthContext'
import PageHeader from '../../components/PageHeader'
import Pill from '../../components/Pill'
import { useLoad } from '../../forms/useLoad'
import { STATUS_LABEL } from '../complaint/wizard'

export const PRIORITY_LABEL: Record<string, string> = { LOW: 'Low', NORMAL: 'Normal', HIGH: 'High', URGENT: 'Urgent' }
export const LABELS = {
  CITIZEN: { title: 'My complaints', eyebrow: 'Citizen services', subtitle: 'Track the complaints you have submitted.' },
  OFFICER: { title: 'Assigned complaints', eyebrow: 'My work', subtitle: 'Only complaints currently assigned to you are shown.' },
  SUPER_ADMIN: { title: 'Global complaint access', eyebrow: 'Administration', subtitle: 'View complaints across departments. All complaint content views are audited.' },
  MANAGER: { title: 'Complaint register', eyebrow: 'Department queue', subtitle: 'Review and allocate complaints in your department.' },
}
export const EMPTY_FILTERS: QueueFilters = { q: '', status: '', priority: '', categoryId: '', unassigned: '' }
export function dateLabel(date?: string) { return date ? new Date(date).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }) : '—' }
export function StatusPill({ status }: { status: string }) {
  return <Pill tone={['CLOSED', 'RESOLVED'].includes(status) ? 'green' : status === 'REJECTED' ? 'red' : status === 'WAITING_FOR_CITIZEN' ? 'amber' : undefined}>{STATUS_LABEL[status] ?? status}</Pill>
}

export default function ComplaintQueuePage({ view }: { view: ComplaintView }) {
  const { user } = useAuth()
  const [draft, setDraft] = useState<QueueFilters>(EMPTY_FILTERS)
  const [filters, setFilters] = useState<QueueFilters>(EMPTY_FILTERS)
  const [page, setPage] = useState(0)
  const { state: categories } = useLoad(fetchCatalogue)
  const department = user?.department?.id
  const set = (key: keyof QueueFilters, value: string) => setDraft(old => ({ ...old, [key]: value }))
  const labels = LABELS[view]
  if (view === 'MANAGER' && !department) return <p role="alert" className="banner banner-error">Your account has no active department. Contact your administrator.</p>
  return <>
    <PageHeader {...labels} actions={view === 'CITIZEN' ? <Link to="/complaints/new" className="btn">＋ New complaint</Link> : undefined} />
    <form className="card workflow-filters" onSubmit={event => { event.preventDefault(); setFilters({ ...draft, q: draft.q.trim() }); setPage(0) }}>
      <div className="field"><label htmlFor="queue-search">Search reference or title</label><input id="queue-search" maxLength={100} value={draft.q} onChange={e => set('q', e.target.value)} placeholder="Reference or title" /></div>
      <div className="field"><label htmlFor="queue-status">Status</label><select id="queue-status" value={draft.status} onChange={e => set('status', e.target.value)}><option value="">All statuses</option>{Object.entries(STATUS_LABEL).map(([code, label]) => <option key={code} value={code}>{label}</option>)}</select></div>
      {view !== 'CITIZEN' && <div className="field"><label htmlFor="queue-priority">Priority</label><select id="queue-priority" value={draft.priority} onChange={e => set('priority', e.target.value)}><option value="">All priorities</option>{Object.entries(PRIORITY_LABEL).map(([code, label]) => <option key={code} value={code}>{label}</option>)}</select></div>}
      <div className="field"><label htmlFor="queue-category">Category</label><select id="queue-category" value={draft.categoryId} onChange={e => set('categoryId', e.target.value)}><option value="">All categories</option>{categories.status === 'ready' && categories.data.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}</select>{categories.status === 'error' && <p className="hint">Category filter unavailable.</p>}</div>
      {(view === 'MANAGER' || view === 'SUPER_ADMIN') && <div className="field"><label htmlFor="queue-assignment">Assignment</label><select id="queue-assignment" value={draft.unassigned} onChange={e => set('unassigned', e.target.value)}><option value="">All assignments</option><option value="true">Unassigned</option><option value="false">Assigned</option></select></div>}
      <div className="form-actions"><button className="btn" type="submit">Apply filters</button><button className="btn2" type="button" onClick={() => { setDraft(EMPTY_FILTERS); setFilters(EMPTY_FILTERS); setPage(0) }}>Clear</button></div>
    </form>
    <QueueResults key={JSON.stringify([view, department, filters, page])} view={view} department={department} filters={filters} page={page} onPage={setPage} />
  </>
}
function QueueResults({ view, department, filters, page, onPage }: { view: ComplaintView; department?: string; filters: QueueFilters; page: number; onPage: (n: number) => void }) {
  const loader = useCallback(() => queue(view, department, filters, page), [view, department, filters, page])
  const { state, reload } = useLoad(loader)
  if (state.status === 'loading') return <p role="status" className="page-status">Loading complaints…</p>
  if (state.status === 'error') return <div className="card"><p className="banner banner-error" role="alert">{state.message}</p><button className="btn2" onClick={reload}>Try again</button></div>
  const { items, hasNext } = state.data
  return <>
    {items.length === 0 ? <section className="card"><EmptyState title="No complaints found">{Object.values(filters).some(Boolean) ? 'Try different filters.' : view === 'CITIZEN' ? 'Your submitted complaints will appear here.' : 'No complaints are currently available in this queue.'}</EmptyState></section> :
      <div className="table-wrap workflow-table"><table className="table">
        <caption className="visually-hidden">{LABELS[view].title}</caption>
        <thead><tr><th>Reference / title</th><th>Category</th><th>Status</th>{view !== 'CITIZEN' && <th>Priority</th>}<th>{view === 'MANAGER' ? 'Officer' : 'Department'}</th><th>Submitted</th><th className="action-header">Action</th></tr></thead>
        <tbody>{items.map(c => <tr key={c.id}>
          <td><div className="code">{c.referenceNumber}</div><strong>{c.title}</strong></td>
          <td>{c.categoryName}</td><td><StatusPill status={c.status} /></td>
          {view !== 'CITIZEN' && <td><Pill tone={c.priority === 'URGENT' ? 'red' : c.priority === 'HIGH' ? 'amber' : undefined}>{PRIORITY_LABEL[c.priority] ?? c.priority}</Pill></td>}
          <td>{view === 'MANAGER' ? c.assigneeEmail ?? 'Unassigned' : c.departmentName}</td><td>{dateLabel(c.submittedAt)}</td>
          <td className="action-cell"><Link className="btn2 btn-sm" to={queuePath(view) + '/' + c.id} aria-label={'Open ' + c.referenceNumber}>{view === 'MANAGER' && !c.assigneeId ? 'Review' : 'Open'}</Link></td>
        </tr>)}</tbody>
      </table></div>}
    <Pagination page={page} hasNext={hasNext} onPage={onPage} summary={items.length ? items.length + (items.length === 1 ? " complaint on this page" : " complaints on this page") : undefined} onRefresh={reload}/>
  </>
}
