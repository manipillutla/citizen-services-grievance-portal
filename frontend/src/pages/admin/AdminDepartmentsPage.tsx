import { EmptyState } from '../../components/ListControls'
import { useState } from 'react'
import { listDepartments, type Department } from '../../api/admin'
import { ActivePill } from '../../components/Pill'
import Modal from '../../components/Modal'
import PageHeader from '../../components/PageHeader'
import { useLoad } from '../../forms/useLoad'
import DepartmentForm from './forms/DepartmentForm'

type Editor = { mode: 'create' } | { mode: 'edit'; department: Department } | null

/** Frame ADM-006 (department management). */
export default function AdminDepartmentsPage() {
  const { state, reload } = useLoad(listDepartments)
  const [editor, setEditor] = useState<Editor>(null)
  const [notice, setNotice] = useState<string | null>(null)

  function saved() {
    setEditor(null)
    setNotice('Department saved.')
    reload()
  }

  return (
    <>
      <PageHeader eyebrow="Organisation" title="Department management" subtitle="Departments are deactivated, never deleted."
        actions={<button type="button" className="btn" onClick={() => { setNotice(null); setEditor({ mode: 'create' }) }}>＋ Add department</button>} />

      {notice && <p role="status" className="banner banner-success">{notice}</p>}
      {state.status === 'loading' && <p role="status">Loading departments…</p>}
      {state.status === 'error' && <p role="alert" className="banner banner-error">{state.message}</p>}
      {state.status === 'ready' && (
        <div className="table-wrap">
          <table className="table">
            <caption className="visually-hidden">Departments</caption>
            <thead><tr><th scope="col">Code</th><th scope="col">Name</th><th scope="col">Status</th><th scope="col" className="action-header"><span className="visually-hidden">Actions</span></th></tr></thead>
            <tbody>
              {state.data.map((d) => (
                <tr key={d.id}>
                  <td className="code">{d.code}</td>
                  <td>{d.name}</td>
                  <td><ActivePill active={d.active} /> {d.triage && <span className="pill">System</span>}</td>
                  <td className="action-cell">
                    <button type="button" className="btn2 btn-sm" aria-label={`Edit ${d.name}`}
                      onClick={() => { setNotice(null); setEditor({ mode: 'edit', department: d }) }}>Edit</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {!state.data.length && <EmptyState title="No departments found."/>}
        </div>
      )}
      <div className="alert info">
        <b>Central Triage</b> is required by the system and cannot be deactivated. A department with active routing rules or staff cannot be deactivated.
      </div>

      {editor && (
        <Modal title={editor.mode === 'edit' ? `Edit ${editor.department.name}` : 'Add department'} onClose={() => setEditor(null)}>
          <DepartmentForm department={editor.mode === 'edit' ? editor.department : undefined} onSaved={saved} onCancel={() => setEditor(null)} />
        </Modal>
      )}
    </>
  )
}
