import { EmptyState, Pagination, RefreshButton } from '../../components/ListControls'
import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { monitorSla, type SlaFilter } from '../../api/sla'
import { queuePath, type ComplaintView } from '../../api/workflow'
import PageHeader from '../../components/PageHeader'
import { useLoad } from '../../forms/useLoad'
import { formatDeadline, SlaBadge } from './SlaPanel'
import { StatusPill } from '../workflow/ComplaintQueuePage'

export default function SlaMonitorPage({view,initialFilter='ALL'}:{view:ComplaintView;initialFilter?:SlaFilter}) {
  const [filter,setFilter]=useState<SlaFilter>(initialFilter)
  const [page,setPage]=useState(0)
  const loader=useCallback(()=>monitorSla(view,filter,page),[view,filter,page])
  const {state,reload}=useLoad(loader)
  return <>
    <PageHeader eyebrow="Service timelines" title={initialFilter==='ESCALATED'?'Escalations':'SLA monitoring'} subtitle="Live service targets within your authorized complaint scope."/>
    <div className="card"><div className="filter-toolbar"><div className="field"><label htmlFor="sla-filter">Filter</label><select id="sla-filter" value={filter} onChange={e=>{setFilter(e.target.value as SlaFilter);setPage(0)}}><option value="ALL">All active tracked complaints</option><option value="APPROACHING">Approaching deadline</option><option value="BREACHED">Breached</option><option value="ESCALATED">Escalated</option><option value="PAUSED">Paused</option></select></div><RefreshButton onClick={reload}/></div>
      <p className="muted">Counts reflect active tracked complaints. Automated checks run every minute on a running server; overlapping flags are possible. Dates on this page are displayed in IST.</p>
      {state.status==='loading'&&<p role="status">Loading SLA monitor…</p>}
      {state.status==='error'&&<p role="alert" className="banner banner-error">{state.message}</p>}
      {state.status==='ready'&&<>
        <div className="sla-metrics">{([['Approaching',state.data.approaching],['Breached',state.data.breached],['Escalated',state.data.escalated],['Paused',state.data.paused]] as const).map(([label,n])=><div className="sla-clock" key={label}><span>{label}</span><strong>{n}</strong></div>)}</div>
        {state.data.items.length===0?<EmptyState title="No active SLA records match this filter."/>:<div className="table-wrap"><table className="table"><thead><tr><th>Complaint</th><th>Status / priority</th><th>First response</th><th>Resolution</th><th>Escalation</th></tr></thead><tbody>{state.data.items.map(c=><tr key={c.id}><td><Link to={queuePath(view)+'/'+c.id}>{c.reference}</Link><br/>{c.title}<div className="mini">{c.department} · Cycle {c.cycle}{c.legacy?' · Upgrade baseline':''}</div></td><td><StatusPill status={c.status}/><div className="mini">{c.priority.charAt(0) + c.priority.slice(1).toLowerCase()}</div></td><td><SlaBadge value={c.responseState}/><div className="mini">{formatDeadline(c.responseDueAt)}</div></td><td><SlaBadge value={c.resolutionState}/><div className="mini">{c.resolutionDueAt?formatDeadline(c.resolutionDueAt):'Paused'}</div></td><td>{c.level?('Level '+c.level):'None'}</td></tr>)}</tbody></table></div>}
        <Pagination page={page} hasNext={state.data.hasNext} onPage={setPage}/>
      </>}
    </div>
  </>
}
