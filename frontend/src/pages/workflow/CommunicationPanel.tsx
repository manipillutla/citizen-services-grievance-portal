import { EmptyState, Pagination } from '../../components/ListControls'
import { useCallback, useRef, useState } from 'react'
import { conversation, internalNotes, postMessage, resolutionHistory, feedbackState, submitFeedback, type ComplaintDetail, type ComplaintView } from '../../api/workflow'
import { useLoad } from '../../forms/useLoad'
import { dateLabel } from './ComplaintQueuePage'

type Props = { detail: ComplaintDetail; view: ComplaintView; onSaved: (message: string) => void }
type Tab = 'conversation' | 'notes' | 'resolutions' | 'feedback'
export default function CommunicationPanel(props: Props) {
  const [tab, setTab] = useState<Tab | null>(null)
  const tabs: [Tab, string][] = [['conversation', 'Citizen conversation'], ['resolutions', 'Resolution history']]
  if (props.view !== 'CITIZEN') tabs.splice(1, 0, ['notes', 'Internal notes'])
  else tabs.push(['feedback', 'Feedback'])
  return <section className="card workflow-actions">
    <h2 className="section">Communication &amp; follow-up</h2>
    <div className="form-actions">{tabs.map(([key, label]) => <button type="button" key={key} className={tab === key ? 'btn' : 'btn2'} aria-pressed={tab === key} onClick={() => setTab(tab === key ? null : key)}>{label}</button>)}</div>
    {(tab === 'conversation' || tab === 'notes') && <Messages key={tab} {...props} internal={tab === 'notes'} />}
    {tab === 'resolutions' && <Resolutions {...props} />}
    {tab === 'feedback' && <FeedbackForm {...props} />}
  </section>
}
function Messages({ detail, view, internal }: Props & { internal: boolean }) {
  const id = detail.complaint.id
  const [page, setPage] = useState(0)
  const [body, setBody] = useState('')
  const [busy, setBusy] = useState(false)
  const running = useRef(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const loader = useCallback(async () => internal ? { messages: await internalNotes(id, view, page), clarification: undefined } : conversation(id, view, page), [id, view, page, internal])
  const { state, reload } = useLoad(loader)
  const canPost = view !== 'SUPER_ADMIN' && !['RESOLVED', 'CLOSED', 'REJECTED'].includes(detail.complaint.status)
  async function send() {
    if (running.current || !body.trim()) return
    running.current = true; setBusy(true); setError(''); setNotice('')
    try {
      await postMessage(id, view, body.trim(), internal)
      setBody(''); setNotice(internal ? 'Internal note saved.' : 'Message sent.'); setPage(0); reload()
    } catch (e) { setError(e instanceof Error ? e.message : 'Message could not be saved.') }
    finally { running.current = false; setBusy(false) }
  }
  return <div className="communication-content">
    <p className="muted">{internal ? 'Staff only. These notes are never included in the citizen conversation or public timeline.' : 'Messages here are visible to the citizen and authorised staff. Use the clarification action to formally request or answer required information.'}</p>
    {state.status === 'loading' && <p role="status">Loading messages…</p>}
    {state.status === 'error' && <><p role="alert" className="banner banner-error">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></>}
    {state.status === 'ready' && <>
      {state.data.clarification && <div className="banner"><b>Open clarification request</b><p className="workflow-text">{state.data.clarification.question}</p>{state.data.clarification.dueDate && <p>Requested by {state.data.clarification.dueDate}</p>}</div>}
      {state.data.messages.items.length === 0 && <EmptyState compact title={internal ? "No internal notes yet." : "No messages yet."}/>}
      <div className="message-list">{state.data.messages.items.map(message => <article className="message-item" key={message.id}><div className="mini"><b>{message.authorRole.replaceAll('_', ' ')}</b> · {message.kind.replaceAll('_', ' ').toLowerCase()} · {dateLabel(message.createdAt)}</div><p className="workflow-text">{message.body}</p></article>)}</div>
      <Pagination page={page} hasNext={state.data.messages.hasNext} onPage={setPage} previousLabel="Newer messages" nextLabel="Older messages" onRefresh={reload}/>
    </>}
    {canPost && <form onSubmit={e => { e.preventDefault(); void send() }}>
      <div className="field"><label htmlFor="message-body">{internal ? 'Internal note' : 'Public message'}</label><textarea id="message-body" rows={3} maxLength={2000} required value={body} disabled={busy} onChange={e => setBody(e.target.value)} /></div>
      {error && <p role="alert" className="banner banner-error">{error}</p>}{notice && <p role="status" className="banner banner-success">{notice}</p>}
      <button className="btn" type="submit" disabled={busy || !body.trim()}>{busy ? 'Saving…' : internal ? 'Save private note' : 'Send message'}</button>
    </form>}
  </div>
}
function Resolutions({ detail, view }: Props) {
  const loader = useCallback(() => resolutionHistory(detail.complaint.id, view), [detail.complaint.id, view])
  const { state, reload } = useLoad(loader)
  if (state.status === 'loading') return <p role="status">Loading resolutions…</p>
  if (state.status === 'error') return <><p role="alert">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></>
  return <div className="message-list">{state.data.length === 0 ? <p className="muted">No completed resolution cycles.</p> : state.data.map(c => <article className="message-item" key={c.cycle}><b>Resolution cycle {c.cycle}</b><p className="mini">{dateLabel(c.resolvedAt)}</p><p className="workflow-text">{c.summary}</p><b>Action taken</b><p className="workflow-text">{c.actionTaken}</p></article>)}</div>
}
function FeedbackForm({ detail }: Props) {
  const id = detail.complaint.id
  const loader = useCallback(() => feedbackState(id), [id])
  const { state, reload } = useLoad(loader)
  const [rating, setRating] = useState(0)
  const [comment, setComment] = useState('')
  const [busy, setBusy] = useState(false)
  const running = useRef(false)
  const [error, setError] = useState('')
  if (state.status === 'loading') return <p role="status">Loading feedback…</p>
  if (state.status === 'error') return <><p role="alert">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></>
  if (state.data.feedback) return <article className="message-item"><b>Feedback submitted for cycle {state.data.cycle}: {state.data.feedback.rating}/5</b><p className="workflow-text">{state.data.feedback.comment}</p><p className="mini">{dateLabel(state.data.feedback.submittedAt)}</p></article>
  if (!state.data.canSubmit) return <p className="muted">Feedback becomes available when the complaint is resolved or closed.</p>
  async function submit() {
    if (running.current || !rating) return
    running.current = true; setBusy(true); setError('')
    try { await submitFeedback(id, detail.complaint.version, rating, comment.trim()); reload() }
    catch (e) { setError(e instanceof Error ? e.message : 'Feedback could not be saved.') }
    finally { running.current = false; setBusy(false) }
  }
  return <form onSubmit={e => { e.preventDefault(); void submit() }}>
    <p>Rate the resolution for cycle {state.data.cycle}. You can submit feedback once per cycle.</p>
    <div className="field"><label htmlFor="feedback-rating">Rating</label><select id="feedback-rating" required value={rating || ''} disabled={busy} onChange={e => setRating(Number(e.target.value))}><option value="">Choose a rating</option>{[1,2,3,4,5].map(n => <option key={n} value={n}>{n}/5</option>)}</select></div>
    <div className="field"><label htmlFor="feedback-comment">Comment (optional)</label><textarea id="feedback-comment" maxLength={1000} value={comment} disabled={busy} onChange={e => setComment(e.target.value)} /></div>
    {error && <p role="alert" className="banner banner-error">{error}</p>}
    <button className="btn" type="submit" disabled={busy || !rating}>{busy ? 'Submitting…' : 'Submit feedback'}</button>
  </form>
}
