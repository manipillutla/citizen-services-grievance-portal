import { EmptyState, RefreshButton } from '../components/ListControls'
import {useState} from 'react'
import {useNavigate} from 'react-router-dom'
import {useAuth} from '../auth/AuthContext'
import {apiFetch} from '../api/http'
import {useLoad} from '../forms/useLoad'
import PageHeader from '../components/PageHeader'
import AccountSettingsTabs from '../components/AccountSettingsTabs'
import {dateLabel} from './workflow/ComplaintQueuePage'
type Session={id:string;startedAt:string;lastRenewedAt:string;expiresAt:string;current:boolean}
const load=()=>apiFetch<Session[]>('/api/v1/me/sessions')
export default function SessionsPage(){
 const {state,reload}=useLoad(load),{logout}=useAuth(),navigate=useNavigate()
 const [busy,setBusy]=useState(false),[error,setError]=useState('')
 async function revoke(row?:Session){if(busy)return;setBusy(true);setError('')
  try{if(row)await apiFetch('/api/v1/me/sessions/'+row.id,{method:'DELETE'});else await apiFetch('/api/v1/me/sessions/sign-out-all',{method:'POST'})
  if(!row||row.current){navigate('/signed-out',{replace:true});await logout()}else reload()
  }catch(e){setError(e instanceof Error?e.message:'Unable to end session.')}finally{setBusy(false)}
 }
 return <><PageHeader eyebrow="Account security" title="Account settings" subtitle="Review and end sign-ins to your own account. Session records show timestamps, not device identities."/><AccountSettingsTabs/>
 {error&&<p role="alert" className="banner banner-error">{error}</p>}
 {state.status==='loading'&&<p role="status">Loading sessions…</p>}
 {state.status==='error'&&<p role="alert" className="banner banner-error">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&<section className="card"><div className="list-toolbar"><h2 className="section">Active sessions</h2><div className="toolbar-actions"><RefreshButton onClick={reload}/><button className="btn-danger btn-sm" disabled={busy} onClick={()=>{if(window.confirm('Sign out of every session?'))void revoke()}}>Sign out everywhere</button></div></div>
 <div className="table-wrap"><table className="table"><thead><tr><th>Session</th><th>Started</th><th>Last renewed</th><th>Expires</th><th className="action-header">Action</th></tr></thead><tbody>{state.data.map(s=><tr key={s.id}><td>{s.current?'Current session':'Other session'}</td><td>{dateLabel(s.startedAt)}</td><td>{dateLabel(s.lastRenewedAt)}</td><td>{dateLabel(s.expiresAt)}</td><td className="action-cell"><button className="btn2 btn-sm" disabled={busy} onClick={()=>{if(window.confirm('End this session?'))void revoke(s)}}>End session</button></td></tr>)}</tbody></table>{!state.data.length&&<EmptyState title="No active sessions." compact/>}</div></section>}</>
}
