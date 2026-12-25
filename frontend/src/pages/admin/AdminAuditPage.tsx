import { EmptyState, Pagination } from '../../components/ListControls'
import { useCallback, useState } from 'react'
import { apiFetch } from '../../api/http'
import PageHeader from '../../components/PageHeader'
import { useLoad } from '../../forms/useLoad'
import { dateLabel } from '../workflow/ComplaintQueuePage'

interface AuditEntry { id: string; occurredAt: string; actorId?: string; actorRole?: string; eventType: string; resourceType?: string; resourceId?: string; outcome: string; correlationId?: string }
interface AuditPage { items: AuditEntry[]; page: number; hasNext: boolean }
const empty = { event: '', outcome: '', resourceId: '' }
export default function AdminAuditPage() {
  const [draft, setDraft] = useState(empty)
  const [filters, setFilters] = useState(empty)
  const [page, setPage] = useState(0)
  const load = useCallback(() => {
    const params = new URLSearchParams({ page: String(page) })
    Object.entries(filters).forEach(([key, value]) => { if (value.trim()) params.set(key, value.trim()) })
    return apiFetch<AuditPage>('/api/v1/admin/audit?' + params)
  }, [filters, page])
  const { state, reload } = useLoad(load)
  return <>
    <PageHeader eyebrow="Administration" title="Audit logs" subtitle="Read-only security and workflow events. Sensitive event details are not exposed." />
    <form className="card workflow-filters" onSubmit={e => { e.preventDefault(); setFilters({ ...draft }); setPage(0) }}>
      <div className="field"><label htmlFor="audit-event">Event type (exact)</label><input id="audit-event" maxLength={80} value={draft.event} onChange={e => setDraft(d => ({ ...d, event: e.target.value }))} /></div>
      <div className="field"><label htmlFor="audit-outcome">Outcome</label><select id="audit-outcome" value={draft.outcome} onChange={e => setDraft(d => ({ ...d, outcome: e.target.value }))}><option value="">All outcomes</option><option>SUCCESS</option><option>DENIED</option><option>FAILURE</option></select></div>
      <div className="field"><label htmlFor="audit-resource">Resource ID (exact)</label><input id="audit-resource" maxLength={64} value={draft.resourceId} onChange={e => setDraft(d => ({ ...d, resourceId: e.target.value }))} /></div>
      <div className="form-actions"><button className="btn">Apply filters</button><button type="button" className="btn2" onClick={() => { setDraft(empty); setFilters(empty); setPage(0) }}>Clear</button></div>
    </form>
    {state.status === 'loading' && <p role="status">Loading audit events…</p>}
    {state.status === 'error' && <p role="alert" className="banner banner-error">{state.message}</p>}
    {state.status === 'ready' && <>
      {state.data.items.length === 0 ? <section className="card"><EmptyState title="No audit events match your filters."/></section> : <div className="table-wrap"><table className="table"><caption className="visually-hidden">Audit events</caption><thead><tr><th>Occurred</th><th>Event / outcome</th><th>Actor</th><th>Resource</th><th>Trace ID</th></tr></thead><tbody>{state.data.items.map(e => <tr key={e.id}><td>{dateLabel(e.occurredAt)}</td><td><b>{e.eventType}</b><div className="mini">{e.outcome}</div></td><td>{e.actorRole ?? 'System'}<div className="mini">{e.actorId ?? '—'}</div></td><td>{e.resourceType ?? '—'}<div className="mini">{e.resourceId}</div></td><td className="mini">{e.correlationId ?? '—'}</td></tr>)}</tbody></table></div>}
      <Pagination page={page} hasNext={state.data.hasNext} onPage={setPage} onRefresh={reload}/>
    </>}
  </>
}
