import { EmptyState } from '../components/ListControls'
import { useCallback } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import PageHeader from '../components/PageHeader'
import { primaryRole, ROLE_LABEL, type RoleKey } from '../layout/navConfig'

import { monitorSla } from '../api/sla'
import { dashboard, queuePath } from '../api/workflow'
import { useLoad } from '../forms/useLoad'
import { STATUS_LABEL } from './complaint/wizard'
import { dateLabel } from './workflow/ComplaintQueuePage'

/** Role-scoped landing page, using the existing dashboard and SLA monitor APIs. */
export default function DashboardPage() {
  const { user, workspace } = useAuth()
  if (!user) return null
  const role = workspace ?? primaryRole(user.roles)
  const firstName = (user.displayName ?? user.email).split(/[\s@]/)[0]

  return (
    <>
      <PageHeader eyebrow={`${ROLE_LABEL[role]} workspace`} title={`Welcome, ${firstName}`}
        subtitle={role==='CITIZEN'?'Track service requests and stay updated.':role==='OFFICER'?'Review assigned work and deadlines.':role==='MANAGER'?'Monitor workload, assignments and service deadlines.':'Manage access, service configuration and operational health.'} />
      {user.department&&<p className="muted">{user.department.name}</p>}
      <div className="dashboard-actions">
        {role==='CITIZEN'?<><Link className="btn" to="/complaints/new">＋ Submit a complaint</Link><Link className="btn2" to="/services">Browse services</Link></>:role==='OFFICER'?<Link className="btn" to="/officer/complaints">Assigned complaints</Link>:role==='MANAGER'?<Link className="btn" to="/manager/complaints">Complaint register</Link>:<Link className="btn" to="/admin/complaints">Open complaints</Link>}
      </div>
      <DashboardMetrics role={role}/>
      {role!=='CITIZEN'&&<SlaOverview role={role}/>}
      {role==='CITIZEN'&&<section className="card workflow-actions"><h2 className="section">Need help?</h2><Link to="/contact">Visit help centre</Link></section>}
      {role==='SUPER_ADMIN'&&<section className="card workflow-actions"><h2 className="section">Administration</h2><div className="quick-links">
        <Link className="btn2" to="/admin/staff">User management</Link><Link className="btn2" to="/admin/departments">Departments</Link><Link className="btn2" to="/admin/catalogue">Categories &amp; routing</Link><Link className="btn2" to="/admin/sla">Priority &amp; SLA policies</Link><Link className="btn2" to="/admin/notification-settings">Notification settings</Link></div><h2 className="section">Operations</h2><div className="quick-links"><Link className="btn2" to="/admin/support">Support requests</Link><Link className="btn2" to="/admin/reports">Reports</Link><Link className="btn2" to="/admin/audit">Audit logs</Link>
      </div></section>}
    </>
  )
}
function SlaOverview({role}:{role:Exclude<RoleKey,'CITIZEN'>}){
  const loader=useCallback(()=>monitorSla(role,'ALL',0),[role])
  const {state,reload}=useLoad(loader)
  const to=role==='SUPER_ADMIN'?'/admin/sla-monitor':role==='MANAGER'?'/manager/sla':'/officer/sla'
  return <section className="card workflow-actions"><h2 className="section">SLA monitoring</h2>
    {state.status==='loading'&&<p role="status">Loading deadlines…</p>}
    {state.status==='error'&&<p role="alert">Deadline summary unavailable. <button className="btn2" onClick={reload}>Retry</button></p>}
    {state.status==='ready'&&<div className="sla-metrics">{([['Approaching',state.data.approaching],['Breached',state.data.breached],['Escalated',state.data.escalated]] as const).map(([label,value])=><div className="sla-clock" key={label}><span>{label}</span><strong>{value}</strong></div>)}</div>}
    <Link to={to}>Open SLA monitoring</Link>
  </section>
}

function DashboardMetrics({ role }: { role: RoleKey }) {
  const loader = useCallback(() => dashboard(role), [role])
  const { state, reload } = useLoad(loader)
  if (state.status === 'loading') return <p role="status">Loading complaint overview…</p>
  if (state.status === 'error') return <section className="card"><p className="muted">Complaint overview unavailable. {state.message}</p><button className="btn2" onClick={reload}>Retry overview</button></section>
  const counts = state.data.statusCounts
  const active = ['SUBMITTED','UNDER_REVIEW','ASSIGNED','IN_PROGRESS','WAITING_FOR_CITIZEN','REOPENED'].reduce((n,s) => n + (counts[s] ?? 0), 0)
  return <>
    <div className="dashboard-counts" data-columns={role === "SUPER_ADMIN" ? "admin" : role === "MANAGER" ? "manager" : "standard"}>
      <section className="card"><span>All complaints</span><strong>{Object.values(counts).reduce((a,b) => a+b,0)}</strong></section>
      <section className="card"><span>Active</span><strong>{active}</strong></section>
      <section className="card"><span>Awaiting citizen</span><strong>{counts.WAITING_FOR_CITIZEN ?? 0}</strong></section>
      <section className="card"><span>Resolved / closed</span><strong>{(counts.RESOLVED ?? 0)+(counts.CLOSED ?? 0)}</strong></section>
      <section className="card"><span>Rejected</span><strong>{counts.REJECTED ?? 0}</strong></section>
      {(role === 'MANAGER' || role === 'SUPER_ADMIN') && <section className="card"><span>Unassigned</span><strong>{state.data.unassigned ?? 0}</strong></section>}
      {role === 'SUPER_ADMIN' && state.data.activeAccounts != null && <section className="card"><span>Active accounts</span><strong>{state.data.activeAccounts}</strong></section>}
    </div>
    {role === 'SUPER_ADMIN' && <div className="row">{([['By department', state.data.byDepartment], ['By category', state.data.byCategory]] as const).map(([label, data]) => <section className="card" key={label}><h2 className="section">{label}</h2>{Object.keys(data ?? {}).length === 0 && <EmptyState title="No complaints to display." compact/>}{Object.entries(data ?? {}).map(([name,count]) => <div className="kv" key={name}><span>{name}</span><b>{count}</b></div>)}</section>)}</div>}
    {role !== 'SUPER_ADMIN' && <section className="card"><div className="toolbar"><h2 className="section">Recent complaints</h2><Link to={queuePath(role)}>View all</Link></div>{state.data.recent.length === 0 ? <EmptyState title="No complaints in your workspace yet." compact/> : <div className="message-list">{state.data.recent.map(c => <article className="message-item" key={c.id}><Link to={queuePath(role) + '/' + c.id}><b>{c.referenceNumber}</b> · {c.title}</Link><p className="mini">{STATUS_LABEL[c.status] ?? c.status} · {dateLabel(c.updatedAt)}</p></article>)}</div>}</section>}
    {role === 'MANAGER' && <section className="card workflow-actions"><h2 className="section">Officer workload</h2>{state.data.workload.length === 0 ? <EmptyState title="No active assigned complaints." compact/> : state.data.workload.map(w => <div className="kv" key={w.officerEmail}><span>{w.officerEmail}</span><b>{w.activeComplaints} active</b></div>)}</section>}
  </>
}
