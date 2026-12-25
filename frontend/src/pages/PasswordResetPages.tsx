import { EmptyState, RefreshButton } from '../components/ListControls'
import { useState } from 'react'
import { Link,useLocation,useNavigate } from 'react-router-dom'
import { apiFetch } from '../api/http'
import { useLoad } from '../forms/useLoad'
import AuthLayout from '../layout/AuthLayout'
import PageHeader from '../components/PageHeader'
const status=()=>apiFetch<{enabled:boolean}>('/api/v1/auth/password-reset/status',{auth:false})
export function ForgotPasswordPage(){
 const {state,reload}=useLoad(status)
 const [email,setEmail]=useState(''),[busy,setBusy]=useState(false),[sent,setSent]=useState(false),[error,setError]=useState('')
 async function send(){if(busy)return;setBusy(true);setError('');try{await apiFetch('/api/v1/auth/password-reset/request',{method:'POST',auth:false,body:{email:email.trim()}});setSent(true)}catch(e){setError(e instanceof Error?e.message:'Request failed.')}finally{setBusy(false)}}
 return <AuthLayout><h1 className="h1">Forgot password?</h1>
 {state.status==='loading'&&<p role="status">Checking reset delivery…</p>}{state.status==='error'&&<p role="alert" className="banner banner-error">{state.message} <button onClick={reload}>Retry</button></p>}
 {state.status==='ready'&&!state.data.enabled&&<p className="banner">Email delivery is not configured on this installation. Contact your portal administrator. If you can sign in, you can change your password in My profile.</p>}
 {state.status==='ready'&&state.data.enabled&&(sent?<p role="status" className="banner banner-success">If the account is eligible, its reset link has been placed in the local demo mail outbox. It expires after 30 minutes. Ask the demo administrator to retrieve it.</p>:<form onSubmit={e=>{e.preventDefault();void send()}}><p className="muted">Local demo delivery only. Enter your account email.</p><div className="field"><label htmlFor="reset-email">Email</label><input id="reset-email" type="email" required autoComplete="username" value={email} onChange={e=>setEmail(e.target.value)}/></div>{error&&<p role="alert" className="banner banner-error">{error}</p>}<button className="btn btn-block" disabled={busy}>{busy?'Requesting…':'Request reset link'}</button></form>)}<p><Link to="/login">Back to login</Link></p></AuthLayout>
}
export function ResetPasswordPage(){
 const {hash}=useLocation(),navigate=useNavigate()
 const token=new URLSearchParams(hash.slice(1)).get('token')??''
 const [password,setPassword]=useState(''),[confirm,setConfirm]=useState(''),[busy,setBusy]=useState(false),[error,setError]=useState('')
 async function reset(){if(busy||password!==confirm)return;setBusy(true);setError('');try{await apiFetch('/api/v1/auth/password-reset/confirm',{method:'POST',auth:false,body:{token,password}});navigate('/login',{replace:true,state:{notice:'Password changed. Sign in with your new password.'}})}catch(e){setError(e instanceof Error?e.message:'Reset failed.')}finally{setBusy(false)}}
 return <AuthLayout><h1 className="h1">Reset password</h1>
 {!/^[A-Za-z0-9_-]{43}$/.test(token)?<p role="alert" className="banner banner-error">This reset link is invalid. Request a new link.</p>:<form onSubmit={e=>{e.preventDefault();void reset()}}><p className="muted">Choose a new password of at least 10 characters. Your previous sessions will be invalidated.</p><div className="field"><label htmlFor="reset-new">New password</label><input id="reset-new" type="password" autoComplete="new-password" required minLength={10} maxLength={72} value={password} onChange={e=>setPassword(e.target.value)}/></div><div className="field"><label htmlFor="reset-confirm">Confirm password</label><input id="reset-confirm" type="password" autoComplete="new-password" required value={confirm} onChange={e=>setConfirm(e.target.value)}/></div>{error&&<p role="alert" className="banner banner-error">{error}</p>}<button className="btn btn-block" disabled={busy||password.length<10||password!==confirm}>Reset password</button></form>}
 <p><Link to="/forgot-password">Request another link</Link> · <Link to="/login">Log in</Link></p></AuthLayout>
}
type Mail={id:string;recipient:string;link:string;createdAt:string;expiresAt:string}
const loadMail=()=>apiFetch<Mail[]>('/api/v1/admin/demo-mail')
export function DemoMailPage(){
 const {state,reload}=useLoad(loadMail)
 return <><PageHeader eyebrow="Local development" title="Demo mail outbox" subtitle="Synthetic password reset links only. This screen is disabled in production."/><p className="alert warn">Use only for synthetic local accounts. Reset links grant access to accounts, so share them privately with the intended demo user.</p><div className="item-actions outbox-toolbar"><RefreshButton onClick={reload}/></div>
 {state.status==='loading'&&<p role="status">Loading outbox…</p>}{state.status==='error'&&<p role="alert" className="banner banner-error">{state.message}</p>}
 {state.status==='ready'&&<div className="table-wrap"><table className="table"><thead><tr><th>Recipient</th><th>Expires</th><th>Local reset link</th></tr></thead><tbody>{state.data.map(m=><tr key={m.id}><td>{m.recipient}</td><td>{new Date(m.expiresAt).toLocaleString()}</td><td><input className="outbox-link" readOnly aria-label={'Reset path for '+m.recipient} value={m.link} onFocus={e=>e.target.select()}/></td></tr>)}</tbody></table>{!state.data.length&&<EmptyState title="No unexpired demo mail."/>}</div>}</>
}
