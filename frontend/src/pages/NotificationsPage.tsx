import Icon from '../components/Icon'
import { EmptyState, Pagination, RefreshButton } from '../components/ListControls'
import { useCallback, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { markAllRead, markRead, notifications } from '../api/notifications'
import { useAuth } from '../auth/AuthContext'
import PageHeader from '../components/PageHeader'
import { useLoad } from '../forms/useLoad'
import { primaryRole } from '../layout/navConfig'
import { queuePath } from '../api/workflow'
import { dateLabel } from './workflow/ComplaintQueuePage'

export default function NotificationsPage() {
  const { user, workspace } = useAuth()
  const role = workspace ?? primaryRole(user?.roles ?? [])
  const [unread, setUnread] = useState(false)
  const [page, setPage] = useState(0)
  const [busy, setBusy] = useState(false)
  const running = useRef(false)
  const [error, setError] = useState('')
  const loader = useCallback(() => notifications(unread, page), [unread, page])
  const { state, reload } = useLoad(loader)
  async function read(id?: string) {
    if (running.current) return
    running.current = true; setBusy(true); setError('')
    try { if (id) await markRead(id); else await markAllRead(); if (unread) setPage(0); reload();window.dispatchEvent(new Event("civicconnect-notifications-changed")) }
    catch (e) { setError(e instanceof Error ? e.message : 'Could not update notifications.') }
    finally { running.current = false; setBusy(false) }
  }
  return <>
    <PageHeader eyebrow="Account" title="Notifications" subtitle="Updates about complaints and actions assigned to your account." />
    <section className="card">
      <div className="list-toolbar notification-toolbar">
        <div className="filter-tabs"><button className={unread ? 'btn2 btn-sm' : 'btn btn-sm'} aria-pressed={!unread} onClick={() => { setUnread(false); setPage(0) }}>All</button>
        <button className={unread ? 'btn btn-sm' : 'btn2 btn-sm'} aria-pressed={unread} onClick={() => { setUnread(true); setPage(0) }}>Unread{state.status === 'ready' ? ' (' + state.data.unreadCount + ')' : ''}</button></div>
        <div className="toolbar-actions"><button className="btn2 btn-sm" disabled={busy || state.status !== 'ready' || !state.data.unreadCount} onClick={() => void read()}><Icon name="checks"/>Mark all as read</button>
        <RefreshButton onClick={reload}/></div>
      </div>
      {error && <p role="alert" className="banner banner-error">{error}</p>}
      {state.status === 'loading' && <p role="status">Loading notifications…</p>}
      {state.status === 'error' && <p role="alert" className="banner banner-error">{state.message}</p>}
      {state.status === 'ready' && <>
        {state.data.items.length === 0 && <EmptyState icon="bell" title={unread ? "No unread notifications." : "No notifications."}/>}
        <div className="message-list">{state.data.items.map(n => <article className={'message-item' + (!n.readAt ? ' notification-unread' : '')} key={n.id}>
          <b>{n.preview}</b><p className="mini">{dateLabel(n.createdAt)} · {n.readAt ? 'Read' : 'Unread'}</p>
          <div className="item-actions"><Link to={queuePath(role) + '/' + n.complaintId}>View complaint</Link>{!n.readAt && <button className="btn2 btn-sm" disabled={busy} onClick={() => void read(n.id)}><Icon name="check"/>Mark read</button>}</div>
        </article>)}</div>
        <Pagination page={page} hasNext={state.data.hasNext} onPage={setPage}/>
      </>}
    </section>
  </>
}
