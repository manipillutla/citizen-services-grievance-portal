import { EmptyState, Pagination, RefreshButton } from '../../components/ListControls'
import {useState,useCallback} from 'react'
import {Link} from 'react-router-dom'
import {useAuth} from '../../auth/AuthContext'
import {apiFetch} from '../../api/http'
import {useLoad} from '../../forms/useLoad'
import PageHeader from '../../components/PageHeader'
import {dateLabel} from '../workflow/ComplaintQueuePage'
type Ticket={id:string;subject:string;body:string;createdAt:string;response?:string;resolvedAt?:string;version:number}
type Page={items:Ticket[];hasNext:boolean}
export default function SupportPanel(){
 const {status}=useAuth()
 if(status==='loading')return <p role="status">Checking session…</p>
 if(status!=='authenticated')return <section className="card"><h2 className="section">Send a message</h2><p>Sign in to send a private portal support request and check replies.</p><Link className="btn" to="/login">Sign in to contact support</Link></section>
 return <SupportInbox admin={false}/>
}
export function AdminSupportPage(){return <><PageHeader eyebrow="Operations" title="Support requests" subtitle="Review and answer portal support messages. Replies remain in the portal."/><SupportInbox admin/></>}
function SupportInbox({admin}:{admin:boolean}){
 const [page,setPage]=useState(0),[open,setOpen]=useState(true),[subject,setSubject]=useState(''),[body,setBody]=useState(''),[busy,setBusy]=useState(false),[err,setErr]=useState(''),[notice,setNotice]=useState('')
 const loader=useCallback(()=>apiFetch<Page>((admin?'/api/v1/admin/support?open='+open+'&':'/api/v1/support?')+'page='+page),[admin,open,page])
 const {state,reload}=useLoad(loader)
 async function send(){setBusy(true);setErr('');setNotice('');try{await apiFetch('/api/v1/support',{method:'POST',body:{subject,body}});setSubject('');setBody('');setNotice('Support message received. Check this page for a reply.');setPage(0);reload()}catch(e){setErr(e instanceof Error?e.message:'Unable to send.')}finally{setBusy(false)}}
 return <>{!admin&&<form className="card workflow-actions" onSubmit={e=>{e.preventDefault();void send()}}><h2 className="section">Send a support message</h2><p className="muted">For synthetic portal questions only. To report a municipal issue, submit a complaint instead. Do not enter sensitive personal information.</p><div className="field"><label htmlFor="support-subject">Subject</label><input id="support-subject" required minLength={5} maxLength={100} value={subject} onChange={e=>setSubject(e.target.value)}/></div><div className="field"><label htmlFor="support-message">Message</label><textarea id="support-message" required minLength={10} maxLength={1000} value={body} onChange={e=>setBody(e.target.value)}/></div>{err&&<p className="banner banner-error" role="alert">{err}</p>}{notice&&<p className="banner banner-success" role="status">{notice}</p>}<button className="btn" disabled={busy}>Send message</button></form>}
 <section className="card workflow-actions"><div className="list-toolbar"><h2 className="section">{admin?'Inbox':'My support messages'}</h2><div className="toolbar-actions">{admin&&<label className="inline-check"><input type="checkbox" checked={open} onChange={e=>{setOpen(e.target.checked);setPage(0)}}/> Open requests only</label>}<RefreshButton onClick={reload}/></div></div>
 {state.status==='loading'&&<p role="status">Loading messages…</p>}{state.status==='error'&&<p role="alert" className="banner banner-error">{state.message}</p>}
 {state.status==='ready'&&<>{!state.data.items.length&&<EmptyState title={admin&&open?"No open support requests.":"No messages."}/>}{state.data.items.map(t=><article className="message-item" key={t.id}><div className="message-heading"><b>{t.subject}</b><span className={"ticket-status "+(t.resolvedAt?"answered":"open")}>{t.resolvedAt?'Answered':'Open'}</span></div><p className="mini">{dateLabel(t.createdAt)}</p><p style={{whiteSpace:'pre-wrap',overflowWrap:'anywhere'}}>{t.body}</p>{t.response&&<p className="support-reply"><b>Support response:</b> {t.response}</p>}{admin&&!t.resolvedAt&&<Reply ticket={t} reload={reload}/>}</article>)}<Pagination page={page} hasNext={state.data.hasNext} onPage={setPage}/></>}</section></>
}
function Reply({ticket,reload}:{ticket:Ticket;reload:()=>void}){
 const [response,setResponse]=useState(''),[busy,setBusy]=useState(false),[err,setErr]=useState('')
 async function send(){setBusy(true);setErr('');try{await apiFetch('/api/v1/admin/support/'+ticket.id+'/reply',{method:'POST',body:{response,version:ticket.version}});reload()}catch(e){setErr(e instanceof Error?e.message:'Unable to answer.')}finally{setBusy(false)}}
 return <form onSubmit={e=>{e.preventDefault();void send()}}><div className="field"><label htmlFor={'reply-'+ticket.id}>Reply</label><textarea id={'reply-'+ticket.id} required maxLength={1000} value={response} onChange={e=>setResponse(e.target.value)}/></div>{err&&<p role="alert" className="banner banner-error">{err}</p>}<div className="item-actions"><button className="btn" disabled={busy||!response.trim()}>Reply and close</button></div></form>
}
