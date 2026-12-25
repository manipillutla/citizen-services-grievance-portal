import { EmptyState, Pagination } from '../../components/ListControls'
import { Link } from 'react-router-dom'
import { useCallback, useRef, useState } from 'react'
import { listDepartments } from '../../api/admin'
import { createStaff, listStaff, type CreateStaff, type Staff } from '../../api/staff'
import PageHeader from '../../components/PageHeader'
import Modal from '../../components/Modal'
import Pill from '../../components/Pill'
import { useLoad } from '../../forms/useLoad'

export default function AdminStaffPage() {
  const [page, setPage] = useState(0)
  const [version, setVersion] = useState(0)
  const [open, setOpen] = useState(false)
  const [notice, setNotice] = useState('')
  return <>
    <PageHeader eyebrow="Organisation" title="Staff accounts" subtitle="Create officer and department-manager accounts. Citizens register through the public website."
      actions={<button className="btn" onClick={() => setOpen(true)}>＋ Create staff account</button>} />
    <Link className="btn2" to="/admin/accounts">Manage all accounts and staff roles</Link>
    {notice && <p role="status" className="banner banner-success">{notice}</p>}
    <StaffTable key={page + ':' + version} page={page} onPage={setPage} />
    {open && <CreateDialog onClose={() => setOpen(false)} onSaved={() => { setOpen(false); setNotice('Staff account created.'); setPage(0); setVersion(v => v + 1) }} />}
  </>
}
function StaffTable({ page, onPage }: { page: number; onPage: (page: number) => void }) {
  const loader = useCallback(() => listStaff(page), [page])
  const { state, reload } = useLoad(loader)
  if (state.status === 'loading') return <p role="status">Loading staff accounts…</p>
  if (state.status === 'error') return <div className="card"><p role="alert" className="banner banner-error">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></div>
  return <>
    <div className="table-wrap"><table className="table"><caption className="visually-hidden">Staff accounts</caption><thead><tr><th>Email</th><th>Role</th><th>Department</th><th>Status</th></tr></thead><tbody>
      {state.data.items.map(s => <tr key={s.id + s.role}><td>{s.email}</td><td>{s.role === 'MANAGER' ? 'Department Manager' : 'Officer'}</td><td>{s.departmentName ?? 'Not assigned'}</td><td><Pill tone={s.accountStatus === 'ACTIVE' ? 'green' : 'amber'}>{s.accountStatus}</Pill></td></tr>)}
    </tbody></table>{state.data.items.length === 0 && <EmptyState title="No staff accounts found."/>}</div>
    <Pagination page={page} hasNext={state.data.hasNext} onPage={onPage}/>
  </>
}
function CreateDialog({ onClose, onSaved }: { onClose: () => void; onSaved: () => void }) {
  const { state, reload } = useLoad(listDepartments)
  const [form, setForm] = useState<CreateStaff>({ email: '', password: '', role: 'OFFICER', departmentId: '' })
  const [busy, setBusy] = useState(false)
  const running = useRef(false)
  const [error, setError] = useState('')
  const set = <K extends keyof CreateStaff>(key: K, value: CreateStaff[K]) => setForm(old => ({ ...old, [key]: value }))
  return <Modal title="Create staff account" onClose={() => { if (!busy) onClose() }}>
    {state.status === 'loading' && <p role="status">Loading departments…</p>}
    {state.status === 'error' && <><p className="banner banner-error" role="alert">{state.message}</p><button className="btn2" onClick={reload}>Retry</button></>}
    {state.status === 'ready' && <form onSubmit={async e => {
      e.preventDefault()
      if (running.current) return
      running.current = true; setBusy(true); setError('')
      try { await createStaff({ ...form, email: form.email.trim() }); setForm(old => ({ ...old, password: '' })); onSaved() }
      catch (err) { setError(err instanceof Error ? err.message : 'Unable to create staff account.') }
      finally { running.current = false; setBusy(false) }
    }}>
      <div className="field"><label htmlFor="staff-email">Work email</label><input id="staff-email" type="email" required maxLength={254} value={form.email} onChange={e => set('email', e.target.value)} disabled={busy} /></div>
      <div className="field"><label htmlFor="staff-role">Role</label><select id="staff-role" value={form.role} onChange={e => set('role', e.target.value as Staff['role'])} disabled={busy}><option value="OFFICER">Officer</option><option value="MANAGER">Department Manager</option></select></div>
      <div className="field"><label htmlFor="staff-department">Department</label><select id="staff-department" required value={form.departmentId} onChange={e => set('departmentId', e.target.value)} disabled={busy}><option value="">Select department</option>{state.data.filter(d => d.active).map(d => <option value={d.id} key={d.id}>{d.name}</option>)}</select></div>
      <div className="field"><label htmlFor="staff-password">Initial password</label><input id="staff-password" type="password" autoComplete="new-password" required minLength={10} maxLength={72} value={form.password} onChange={e => set('password', e.target.value)} disabled={busy} /><p className="hint">Use a strong unique password. Share it privately with the staff member; password reset is not implemented yet.</p></div>
      {error && <p role="alert" className="banner banner-error">{error}</p>}
      <div className="form-actions"><button className="btn" type="submit" disabled={busy}>{busy ? 'Creating…' : 'Create account'}</button><button className="btn2" type="button" disabled={busy} onClick={onClose}>Cancel</button></div>
    </form>}
  </Modal>
}
