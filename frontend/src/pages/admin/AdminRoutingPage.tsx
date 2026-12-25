import { EmptyState } from '../../components/ListControls'
import { useState } from 'react'
import { apiFetch } from '../../api/http'
import { listCategories,listSubcategories,listDepartments } from '../../api/admin'
import { fetchAreas } from '../../api/catalogue'
import { useLoad } from '../../forms/useLoad'
import PageHeader from '../../components/PageHeader'
import RouteTabs from '../../components/RouteTabs'
import { CATALOGUE_TABS } from './AdminCategoriesPage'
type Rule={id:string;categoryId:string;subcategoryId:string|null;areaId:string|null;departmentId:string;order:number;version:number;validFrom:string;validTo:string|null;active:boolean}
type Routed={departmentName:string;ruleId:string|null;triageFallback:boolean;ruleVersion:number|null}
async function load(){const [rules,categories,subcategories,departments,areas]=await Promise.all([apiFetch<Rule[]>('/api/v1/admin/routing-rules'),listCategories(),listSubcategories(),listDepartments(),fetchAreas()]);return {rules,categories,subcategories,departments,areas}}
export default function AdminRoutingPage(){const {state,reload}=useLoad(load)
 return <><PageHeader eyebrow="Catalogue" title="Routing rules" subtitle="Configure specific routes for future complaints and test the effective rule. Category defaults stay in Categories."/><RouteTabs items={CATALOGUE_TABS} label="Catalogue sections"/>
 {state.status==='loading'&&<p role="status">Loading rules…</p>}{state.status==='error'&&<p role="alert" className="banner banner-error">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&<RuleEditor data={state.data} reload={reload}/>}</>
}
function RuleEditor({data,reload}:{data:Awaited<ReturnType<typeof load>>;reload:()=>void}){
 const [cat,setCat]=useState(''),[sub,setSub]=useState(''),[area,setArea]=useState(''),[dept,setDept]=useState(''),[from,setFrom]=useState(new Date().toLocaleDateString('en-CA',{timeZone:'Asia/Kolkata'})),[to,setTo]=useState(''),[order,setOrder]=useState(100)
 const [busy,setBusy]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState(''),[preview,setPreview]=useState<Routed|null>(null)
 const [retire,setRetire]=useState<Rule|null>(null),[reason,setReason]=useState('')
 const opts=data.subcategories.filter(s=>s.categoryId===cat&&s.active)
 const names=(list:{id:string;name:string}[],id:string|null)=>id?list.find(x=>x.id===id)?.name??'Inactive / unavailable':'All'
 async function create(){if(busy)return;setBusy(true);setError('');setNotice('');try{await apiFetch('/api/v1/admin/routing-rules',{method:'POST',body:{categoryId:cat,subcategoryId:sub||null,areaId:area||null,departmentId:dept,order,validFrom:from,validTo:to||null}});setNotice('Rule created.');reload()}catch(e){setError(e instanceof Error?e.message:'Create failed.')}finally{setBusy(false)}}
 async function test(){setError('');setPreview(null);try{const q=new URLSearchParams({categoryId:cat,subcategoryId:sub});if(area)q.set('areaId',area);setPreview(await apiFetch<Routed>('/api/v1/admin/routing-rules/test?'+q))}catch(e){setError(e instanceof Error?e.message:'Preview failed.')}}
 async function deactivate(){if(!retire||busy)return;setBusy(true);setError('');try{await apiFetch('/api/v1/admin/routing-rules/'+retire.id+'/retire',{method:'POST',body:{version:retire.version,reason:reason.trim()}});setRetire(null);setNotice('Rule retired.');reload()}catch(e){setError(e instanceof Error?e.message:'Retire failed.')}finally{setBusy(false)}}
 return <>
 {error&&<p role="alert" className="banner banner-error">{error}</p>}{notice&&<p role="status" className="banner banner-success">{notice}</p>}
 <section className="card"><h2 className="section">Add specific rule / preview routing</h2><form onSubmit={e=>{e.preventDefault();void create()}}>
 <div className="sla-grid"><div className="field"><label htmlFor="route-cat">Category</label><select id="route-cat" required value={cat} onChange={e=>{setCat(e.target.value);setSub('');setPreview(null)}}><option value="">Select category</option>{data.categories.filter(c=>c.active).map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
 <div className="field"><label htmlFor="route-sub">Subcategory</label><select id="route-sub" value={sub} onChange={e=>{setSub(e.target.value);setPreview(null)}}><option value="">All subcategories</option>{opts.map(s=><option key={s.id} value={s.id}>{s.name}</option>)}</select></div>
 <div className="field"><label htmlFor="route-area">Ward / area</label><select id="route-area" value={area} onChange={e=>{setArea(e.target.value);setPreview(null)}}><option value="">All areas</option>{data.areas.map(a=><option key={a.id} value={a.id}>{a.name}</option>)}</select></div>
 <div className="field"><label htmlFor="route-dept">Target department</label><select id="route-dept" required value={dept} onChange={e=>setDept(e.target.value)}><option value="">Select department</option>{data.departments.filter(d=>d.active&&!d.triage).map(d=><option key={d.id} value={d.id}>{d.name}</option>)}</select></div>
 <div className="field"><label htmlFor="route-from">Effective from</label><input id="route-from" type="date" required value={from} onChange={e=>setFrom(e.target.value)}/></div>
 <div className="field"><label htmlFor="route-to">Effective until (optional)</label><input id="route-to" type="date" min={from} value={to} onChange={e=>setTo(e.target.value)}/></div>
 <div className="field"><label htmlFor="route-order">Rule order (lower wins)</label><input id="route-order" type="number" min={1} max={10000} required value={order} onChange={e=>setOrder(Number(e.target.value))}/></div></div>
 <div className="form-actions"><button className="btn" disabled={busy||!cat||!dept||(!sub&&!area)}>Create rule</button><button type="button" className="btn2" disabled={!cat||!sub} onClick={()=>void test()}>Preview today's route</button></div></form>
 {preview&&<p role="status" className="banner">{preview.departmentName}{preview.triageFallback?' · Central Triage fallback':' · rule version '+preview.ruleVersion}</p>}</section>
 <section className="card workflow-actions"><h2 className="section">Configured rules</h2><div className="table-wrap"><table className="table"><thead><tr><th>Scope</th><th>Department</th><th>Effective period</th><th>Status</th><th className="action-header">Action</th></tr></thead><tbody>{data.rules.map(r=><tr key={r.id}><td>{names(data.categories,r.categoryId)}<br/>{names(data.subcategories,r.subcategoryId)} · {names(data.areas,r.areaId)}</td><td>{names(data.departments,r.departmentId)}</td><td>{r.validFrom} – {r.validTo??'Open'} · v{r.version}</td><td>{r.active?'Active':'Retired'}</td><td>{r.active&&(r.subcategoryId||r.areaId)?<button className="btn2 btn-sm" onClick={()=>{setRetire(r);setReason('')}}>Retire</button>:!r.subcategoryId&&!r.areaId?'Category default':'—'}</td></tr>)}</tbody></table>{!data.rules.length&&<EmptyState title="No routing rules configured." compact/>}</div>
 {retire&&<form onSubmit={e=>{e.preventDefault();void deactivate()}}><h3>Retire rule for {names(data.categories,retire.categoryId)}</h3><div className="field"><label htmlFor="retire-reason">Reason</label><textarea id="retire-reason" required maxLength={300} value={reason} onChange={e=>setReason(e.target.value)}/></div><button className="btn" disabled={busy||!reason.trim()}>Confirm retirement</button> <button type="button" className="btn2" onClick={()=>setRetire(null)}>Cancel</button></form>}</section>
 </>
}
