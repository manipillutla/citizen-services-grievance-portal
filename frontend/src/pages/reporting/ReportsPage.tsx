import { EmptyState, Pagination, RefreshButton } from '../../components/ListControls'
import Icon from '../../components/Icon'
import { useCallback,useState } from 'react'
import { apiFetch } from '../../api/http'
import PageHeader from '../../components/PageHeader'
import { useLoad } from '../../forms/useLoad'
import { Link, useSearchParams } from 'react-router-dom'
import { dateLabel } from '../workflow/ComplaintQueuePage'

type Group={name:string;total:number;active:number;resolved:number;rejected:number}
type Team={id:string;email:string;active:number;waiting:number;resolved:number}
type Report={from:string;to:string;departments:Group[];categories:Group[];team:Team[];outcomes:{tracked:number;legacy:number;responseMet:number;responseBreached:number;resolutionMet:number;resolutionBreached:number;escalated:number;feedbackCount:number;averageRating?:number}}
const date=(d:Date)=>d.toLocaleDateString('en-CA',{timeZone:'Asia/Kolkata'})
function exportCsv(report:Report){
 const cell=(v:unknown)=>{const s=String(v??'');return '"'+(/^[=+@\-\t\r]/.test(s)?"'"+s:s).replaceAll('"','""')+'"'}
 const rows:unknown[][]=[['Period from',report.from,'Period to',report.to],['Group','Name','Total','Active','Resolved/closed','Rejected'],
 ...report.departments.map(r=>['Department',r.name,r.total,r.active,r.resolved,r.rejected]),
 ...report.categories.map(r=>['Category',r.name,r.total,r.active,r.resolved,r.rejected]),
 [],['SLA / feedback outcome','Count'],...Object.entries(report.outcomes)]
 const blob=new Blob(['\uFEFF'+rows.map(row=>row.map(cell).join(',')).join('\r\n')],{type:'text/csv;charset=utf-8'})
 const url=URL.createObjectURL(blob),a=document.createElement('a');a.href=url;a.download='civicconnect-report-'+report.from+'-'+report.to+'.csv';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000)
}
export default function ReportsPage({view}:{view:'MANAGER'|'SUPER_ADMIN'}){
 const [params]=useSearchParams()
 const teamView=view==='MANAGER'&&params.get('view')==='team'
 const [from,setFrom]=useState(date(new Date(Date.now()-29*86400000))),[to,setTo]=useState(date(new Date()))
 const [range,setRange]=useState({from,to})
 const loader=useCallback(()=>apiFetch<Report>('/api/v1/reports/summary?'+new URLSearchParams({view,...range})),[view,range])
 const {state,reload}=useLoad(loader)
 return <><PageHeader eyebrow="Analytics" title={teamView?'Team workload':view==='MANAGER'?'Department reports':'Platform reports'} subtitle={teamView?'Current workload of active officers in your department, across all dates.':'Report on complaints submitted within the selected period, using their current department assignment.'}/>
 {!teamView&&<form className="card filter-toolbar report-filters" onSubmit={e=>{e.preventDefault();setRange({from,to})}}><div className="field"><label htmlFor="report-from">From date</label><input id="report-from" type="date" required value={from} onChange={e=>setFrom(e.target.value)}/></div><div className="field"><label htmlFor="report-to">To date</label><input id="report-to" type="date" required min={from} value={to} onChange={e=>setTo(e.target.value)}/></div><button className="btn" disabled={!from||!to||from>to}>Apply period</button></form>}
 {state.status==='loading'&&<p role="status">Loading report…</p>}{state.status==='error'&&<p className="banner banner-error" role="alert">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&!teamView&&<><div className="list-toolbar report-meta"><p className="muted">Period: {state.data.from} to {state.data.to}, IST. Each SLA cycle is counted separately. Upgrade-baseline cycles are included and identified; current escalation count is per complaint.</p><button className="btn2 btn-sm" type="button" onClick={()=>exportCsv(state.data)}><Icon name="download"/>Export summary CSV</button></div>
 <OutcomeMetrics outcomes={state.data.outcomes}/>
 <SummaryTable title="Complaints by department" rows={state.data.departments}/><SummaryTable title="Complaints by category" rows={state.data.categories}/></>}
 {state.status==='ready'&&teamView&&<section className="card workflow-actions"><div className="list-toolbar"><h2 className="section">Current officer workload (all dates)</h2><RefreshButton onClick={reload} label="Refresh workload"/></div><div className="table-wrap"><table className="table numeric-table"><thead><tr><th>Officer</th><th>Active</th><th>Waiting for citizen</th><th>Currently resolved / closed</th></tr></thead><tbody>{state.data.team.map(r=><tr key={r.id}><td>{r.email}</td><td>{r.active}</td><td>{r.waiting}</td><td>{r.resolved}</td></tr>)}</tbody></table>{!state.data.team.length&&<EmptyState title="No active officers in this department." compact/>}</div><div className="item-actions"><Link className="btn" to="/manager/complaints">Open complaint register</Link></div></section>}
 </>
}
type Metric = { label: string; value: number | string; tone?: 'met' | 'breached'; detail?: string }
function Metrics({ title, items }: { title: string; items: Metric[] }) {
 return <section className="card report-metric-group"><h2 className="section">{title}</h2>
  <div className="report-metric-grid">{items.map(metric => <div className="report-metric" key={metric.label}>
   <span>{metric.label}{metric.detail && <details className="metric-help"><summary aria-label={'About ' + metric.label}><Icon name="help"/></summary><span className="metric-help-text">{metric.detail}</span></details>}</span>
   <strong className={metric.tone ? 'metric-' + metric.tone : undefined}>{metric.value}</strong>
  </div>)}</div>
 </section>
}
function OutcomeMetrics({ outcomes: o }: { outcomes: Report['outcomes'] }) {
 return <div className="report-metric-groups">
  <Metrics title="SLA overview" items={[
   { label: 'Tracked SLA cycles', value: o.tracked },
   { label: 'Upgrade baselines', value: o.legacy, detail: 'Cycles initialized for complaints that existed before SLA tracking was introduced. Included in the tracked cycle count.' },
   { label: 'Escalated complaints', value: o.escalated },
  ]}/>
  <Metrics title="Service performance" items={[
   { label: 'Response met', value: o.responseMet, tone: 'met' },
   { label: 'Response breached', value: o.responseBreached, tone: 'breached' },
   { label: 'Resolution met', value: o.resolutionMet, tone: 'met' },
   { label: 'Resolution breached', value: o.resolutionBreached, tone: 'breached' },
  ]}/>
  <Metrics title="Citizen feedback" items={[
   { label: 'Feedback responses', value: o.feedbackCount },
   { label: 'Average rating', value: o.averageRating?.toFixed(1) ?? '—' },
  ]}/>
 </div>
}
function SummaryTable({title,rows}:{title:string;rows:Group[]}){return <section className="card workflow-actions"><h2 className="section">{title}</h2><div className="table-wrap"><table className="table numeric-table"><thead><tr><th>Name</th><th>Total</th><th>Active</th><th>Resolved / closed</th><th>Rejected</th></tr></thead><tbody>{rows.map(r=><tr key={r.name}><td>{r.name}</td><td>{r.total}</td><td>{r.active}</td><td>{r.resolved}</td><td>{r.rejected}</td></tr>)}</tbody></table>{!rows.length&&<EmptyState title="No complaints in this period." compact/>}</div></section>}
type Row={id:string;reference:string;category:string;assignedAt:string;endedAt?:string;current:boolean}
export function WorkHistoryPage(){
 const [page,setPage]=useState(0)
 const loader=useCallback(()=>apiFetch<{items:Row[];hasNext:boolean}>('/api/v1/work-queue/history?page='+page),[page])
 const {state,reload}=useLoad(loader)
 return <><PageHeader eyebrow="Officer workspace" title="Assignment history" subtitle="Read-only record of your own current and previous assignments. Former assignments do not grant access to complaint contents."/>
 {state.status==='loading'&&<p role="status">Loading assignment history…</p>}{state.status==='error'&&<p role="alert" className="banner banner-error">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&<><div className="table-wrap"><table className="table"><thead><tr><th>Reference</th><th>Category</th><th>Assigned</th><th>Ended</th></tr></thead><tbody>{state.data.items.map((r,i)=><tr key={r.id+r.assignedAt+i}><td>{r.current?<Link to={'/officer/complaints/'+r.id}>{r.reference}</Link>:r.reference}</td><td>{r.category}</td><td>{dateLabel(r.assignedAt)}</td><td>{r.endedAt?dateLabel(r.endedAt):'Current'}</td></tr>)}</tbody></table>{!state.data.items.length&&<EmptyState title="No assignment history yet."/>}</div><Pagination page={page} hasNext={state.data.hasNext} onPage={setPage}/></>}
 </>
}
