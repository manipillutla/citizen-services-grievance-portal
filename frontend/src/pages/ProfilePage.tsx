import { useState } from 'react'
import { apiFetch } from '../api/http'
import type { AuthUser } from '../api/auth'
import PageHeader from '../components/PageHeader'
import { useLoad } from '../forms/useLoad'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import AccountSettingsTabs, { accountTab } from '../components/AccountSettingsTabs'
import { usePortalAlertsContext } from '../layout/PortalAlertsContext'
import { ROLE_LABEL, type RoleKey } from '../layout/navConfig'

interface Profile { account:AuthUser; address:string|null; preferredLanguage:string|null; version:number }
const load=()=>apiFetch<Profile>('/api/v1/me/profile')
export default function ProfilePage(){
  const {pathname,search}=useLocation()
  const tab=accountTab(pathname,search)
  return <><PageHeader eyebrow="Account" title="Account settings" subtitle="Manage your profile, security and notification preferences."/>
    <AccountSettingsTabs/>
    {tab==='profile'&&<ProfileSection/>}
    {tab==='password'&&<PasswordForm/>}
    {tab==='alerts'&&<BrowserAlerts/>}
  </>
}
function ProfileSection(){
  const {state,reload}=useLoad(load)
  return <>
    {state.status==='loading'&&<p role="status">Loading profile…</p>}
    {state.status==='error'&&<div className="card account-form"><p className="banner banner-error" role="alert">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></div>}
    {state.status==='ready'&&<ProfileForm key={state.data.version} profile={state.data} reload={reload}/>}
  </>
}
function BrowserAlerts(){
  const alerts=usePortalAlertsContext()
  return <section className="card account-form"><h2 className="section">Browser alerts</h2>
    <p>In-app notifications are always available. Optional browser alerts can show a generic message while this signed-in portal is open, including on supported phones.</p>
    <p className="muted">This is not SMS, email or background push. Permission and browser support are required. Alerts are off when you start a new signed-in session.</p>
    {alerts?.supported ? <button className="btn" type="button" aria-pressed={alerts.enabled} onClick={()=>void alerts.toggle()}>{alerts.enabled?'Disable browser alerts':'Enable browser alerts'}</button> : <p role="status">Browser alerts are unavailable here. Your notification inbox still works.</p>}
    {alerts?.message&&<p role="status">{alerts.message}</p>}
  </section>
}
function ProfileForm({profile,reload}:{profile:Profile;reload:()=>void}){
  const [saved,setSaved]=useState(profile)
  const [name,setName]=useState(profile.account.displayName??'')
  const [phone,setPhone]=useState(profile.account.phone??'')
  const [address,setAddress]=useState(profile.address??'')
  const [busy,setBusy]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState('')
  const citizen=profile.account.roles.includes('CITIZEN')
  async function save(){
    if(busy)return
    setBusy(true);setError('');setNotice('')
    try{
      const result=await apiFetch<Profile>('/api/v1/me/profile',{method:'PUT',body:{version:saved.version,displayName:name.trim(),phone:phone.trim()||null,address:citizen?address.trim()||null:null,preferredLanguage:citizen?saved.preferredLanguage:null}})
      setSaved(result);setNotice('Profile saved. The workspace name will refresh the next time you reload the page.')
    }catch(e){setError(e instanceof Error?e.message:'Unable to save profile.')}finally{setBusy(false)}
  }
  return <section className="card account-form"><form onSubmit={e=>{e.preventDefault();void save()}}>
    <div className="field"><label htmlFor="profile-email">Sign-in email</label><input id="profile-email" value={saved.account.email} readOnly/></div>
    <div className="field"><label htmlFor="profile-name">Display name</label><input id="profile-name" required maxLength={120} value={name} onChange={e=>setName(e.target.value)}/></div>
    <div className="field"><label htmlFor="profile-phone">Phone number (optional, unverified)</label><input id="profile-phone" type="tel" maxLength={20} value={phone} onChange={e=>setPhone(e.target.value)}/></div>
    {citizen&&<div className="field"><label htmlFor="profile-address">Address (optional)</label><textarea id="profile-address" maxLength={300} value={address} onChange={e=>setAddress(e.target.value)}/></div>}
    <div className="field"><label>Roles</label><p>{saved.account.roles.map(r=>ROLE_LABEL[r as RoleKey]??r).join(', ')}</p></div>
    {saved.account.department&&<div className="field"><label>Department</label><p>{saved.account.department.name}</p></div>}
    {error&&<p className="banner banner-error" role="alert">{error}</p>}{notice&&<p className="banner banner-success" role="status">{notice}</p>}
    <div className="form-actions"><button className="btn" disabled={busy||!name.trim()}>{busy?'Saving…':'Save profile'}</button><button type="button" className="btn2 btn-sm" disabled={busy} onClick={reload}>Refresh</button></div>
  </form></section>
}

function PasswordForm(){
 const {logout}=useAuth(),navigate=useNavigate()
 const [current,setCurrent]=useState(''),[next,setNext]=useState(''),[confirm,setConfirm]=useState('')
 const [busy,setBusy]=useState(false),[error,setError]=useState('')
 async function change(){if(busy||next!==confirm)return;setBusy(true);setError('')
 try{await apiFetch('/api/v1/me/password',{method:'POST',body:{currentPassword:current,newPassword:next}});setCurrent('');setNext('');setConfirm('');navigate('/signed-out',{replace:true});await logout()}
 catch(e){setError(e instanceof Error?e.message:'Password change failed.')}finally{setBusy(false)}}
 return <section className="card account-form"><h2 className="section">Change password</h2><p className="muted">All active sessions are invalidated when the password changes. Sign in again using your new password.</p>
 <form onSubmit={e=>{e.preventDefault();void change()}}>
 <div className="field"><label htmlFor="old-password">Current password</label><input id="old-password" type="password" autoComplete="current-password" required maxLength={72} value={current} onChange={e=>setCurrent(e.target.value)}/></div>
 <div className="field"><label htmlFor="new-password">New password</label><input id="new-password" type="password" autoComplete="new-password" required minLength={10} maxLength={72} value={next} onChange={e=>setNext(e.target.value)}/></div>
 <div className="field"><label htmlFor="confirm-password">Confirm new password</label><input id="confirm-password" type="password" autoComplete="new-password" required value={confirm} onChange={e=>setConfirm(e.target.value)}/></div>
 {error&&<p role="alert" className="banner banner-error">{error}</p>}
 <button className="btn" disabled={busy||!current||next.length<10||next!==confirm}>{busy?'Changing…':'Change password and sign out'}</button>
 </form></section>
}
