import { EmptyState, Pagination } from '../../components/ListControls'
import { useState,useCallback } from 'react'
import { apiFetch } from '../../api/http'
import { listDepartments } from '../../api/admin'
import { useLoad } from '../../forms/useLoad'
import PageHeader from '../../components/PageHeader'
import { Link } from 'react-router-dom'
import Modal from '../../components/Modal'

type Account={id:string;email:string;displayName?:string;status:string;roles:string[];department?:string;version:number}
type AccountPage={items:Account[];page:number;hasNext:boolean}
export default function AdminAccountsPage(){
 const [search,setSearch]=useState(''),[q,setQ]=useState(''),[page,setPage]=useState(0),[edit,setEdit]=useState<{account:Account;type:'status'|'role'}|null>(null),[notice,setNotice]=useState('')
 const loader=useCallback(()=>apiFetch<AccountPage>('/api/v1/admin/accounts?'+new URLSearchParams({page:String(page),q})),[page,q])
 const {state,reload}=useLoad(loader)
 return <><PageHeader eyebrow="Organisation" title="Account and role management" subtitle="Find citizens and staff, manage active status and move eligible staff between departments or staff roles."/>
 <div className="form-actions"><Link className="btn2" to="/admin/staff">Staff account creation</Link><Link className="btn2" to="/admin/demo-mail">Local demo mail outbox</Link></div>
 <form className="filter-toolbar account-search" onSubmit={e=>{e.preventDefault();setQ(search.trim());setPage(0)}}><div className="field"><label htmlFor="account-search">Search name or email</label><input id="account-search" maxLength={100} value={search} onChange={e=>setSearch(e.target.value)}/></div><button className="btn2">Search</button></form>
 {notice&&<p className="banner banner-success" role="status">{notice}</p>}
 {state.status==='loading'&&<p role="status">Loading accounts…</p>}{state.status==='error'&&<p className="banner banner-error" role="alert">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&<><div className="table-wrap"><table className="table"><thead><tr><th>Name / email</th><th>Roles</th><th>Department</th><th>Status</th><th className="action-header">Actions</th></tr></thead><tbody>{state.data.items.map(a=><tr key={a.id}><td>{a.displayName??'—'}<br/>{a.email}</td><td>{a.roles.join(', ')}</td><td>{a.department??'—'}</td><td>{a.status}</td><td className="action-cell">{a.roles.includes('SUPER_ADMIN')?'Protected':<><button className="btn2 btn-sm" onClick={()=>setEdit({account:a,type:'status'})}>{a.status==='ACTIVE'?'Deactivate':'Activate'}</button> {a.roles.length===1&&['OFFICER','MANAGER'].includes(a.roles[0])&&<button className="btn2 btn-sm" onClick={()=>setEdit({account:a,type:'role'})}>Change staff role</button>}</>}</td></tr>)}</tbody></table>{!state.data.items.length&&<EmptyState title="No matching account."/>}</div>
 <Pagination page={page} hasNext={state.data.hasNext} onPage={setPage}/></>}
 {edit&&<AccountEditor key={edit.account.id+edit.type} {...edit} close={()=>setEdit(null)} saved={()=>{setEdit(null);setNotice('Account updated. Its previous sessions are invalidated.');reload()}}/>}</>
}
function AccountEditor({account,type,close,saved}:{account:Account;type:'status'|'role';close:()=>void;saved:()=>void}){
 const {state}=useLoad(listDepartments)
 const [role,setRole]=useState(account.roles[0]),[dept,setDept]=useState(''),[reason,setReason]=useState(''),[busy,setBusy]=useState(false),[error,setError]=useState('')
 const active=account.status!=='ACTIVE'
 async function submit(){if(busy||!reason.trim())return;setBusy(true);setError('')
 try{await apiFetch('/api/v1/admin/accounts/'+account.id+'/'+(type==='status'?'status':'staff-role'),{method:'POST',body:type==='status'?{version:account.version,active,reason:reason.trim()}:{version:account.version,role,departmentId:dept,reason:reason.trim()}});saved()}
 catch(e){setError(e instanceof Error?e.message:'Update failed.')}finally{setBusy(false)}}
 return <Modal title={type==='role'?'Change staff role / department':active?'Activate account':'Deactivate account'} onClose={()=>{if(!busy)close()}}>
 <p>{account.email}</p><p className="muted">Existing sessions will be invalidated. Active officer assignments must be reassigned first. Citizen and Super Admin role changes are not permitted.</p>
 <form onSubmit={e=>{e.preventDefault();void submit()}}>{type==='role'&&<><div className="field"><label htmlFor="account-role">Role</label><select id="account-role" value={role} onChange={e=>setRole(e.target.value)}><option>OFFICER</option><option>MANAGER</option></select></div>
 <div className="field"><label htmlFor="account-dept">Department</label><select id="account-dept" required value={dept} onChange={e=>setDept(e.target.value)}><option value="">Choose department</option>{state.status==='ready'&&state.data.filter(d=>d.active).map(d=><option key={d.id} value={d.id}>{d.name}</option>)}</select></div></>}
 <div className="field"><label htmlFor="account-reason">Reason</label><textarea id="account-reason" required maxLength={300} value={reason} onChange={e=>setReason(e.target.value)}/></div>
 {error&&<p className="banner banner-error" role="alert">{error}</p>}
 <div className="form-actions"><button className="btn" disabled={busy||!reason.trim()||(type==='role'&&!dept)}>{busy?'Saving…':'Confirm change'}</button><button type="button" className="btn2" disabled={busy} onClick={close}>Cancel</button></div>
 </form></Modal>
}
