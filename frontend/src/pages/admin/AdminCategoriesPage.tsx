import { EmptyState } from '../../components/ListControls'
import { useState } from 'react'
import { listCategories, listDepartments, listSubcategories, type CategoryAdmin } from '../../api/admin'
import Modal from '../../components/Modal'
import PageHeader from '../../components/PageHeader'
import { ActivePill } from '../../components/Pill'
import RouteTabs from '../../components/RouteTabs'
import { useLoad } from '../../forms/useLoad'
import CategoryForm from './forms/CategoryForm'

export const CATALOGUE_TABS = [
  { to: '/admin/catalogue/categories', label: 'Categories' },
  { to: '/admin/catalogue/subcategories', label: 'Subcategories' },
  { to: '/admin/catalogue/routing', label: 'Routing rules' },
]

async function loadCategoriesPage() {
  const [categories, subcategories, departments] = await Promise.all([listCategories(), listSubcategories(), listDepartments()])
  return { categories, subcategories, departments }
}

type Editor = { category?: CategoryAdmin } | null

/** Frame ADM-007 (category management). */
export default function AdminCategoriesPage() {
  const { state, reload } = useLoad(loadCategoriesPage)
  const [editor, setEditor] = useState<Editor>(null)
  const [notice, setNotice] = useState<string | null>(null)

  function saved() {
    setEditor(null)
    setNotice('Category saved.')
    reload()
  }

  return (
    <>
      <PageHeader eyebrow="Catalogue" title="Category management"
        subtitle="Inactive categories disappear from the complaint form; existing complaints keep them." />
      <RouteTabs items={CATALOGUE_TABS} label="Catalogue sections" />
      <div className="toolbar">
        <h2>Categories</h2>
        <button type="button" className="btn" onClick={() => { setNotice(null); setEditor({}) }}>＋ Add category</button>
      </div>

      {notice && <p role="status" className="banner banner-success">{notice}</p>}
      {state.status === 'loading' && <p role="status">Loading the catalogue…</p>}
      {state.status === 'error' && <p role="alert" className="banner banner-error">{state.message}</p>}
      {state.status === 'ready' && (() => {
        const { categories, subcategories, departments } = state.data
        const departmentName = new Map(departments.map((d) => [d.id, d.name]))
        return (
          <>
            <div className="table-wrap">
              <table className="table">
                <caption className="visually-hidden">Categories</caption>
                <thead><tr><th scope="col">Code</th><th scope="col">Category</th><th className="numeric-cell" scope="col">Subcategories</th><th scope="col">Default department</th><th scope="col">Status</th><th scope="col" className="action-header"><span className="visually-hidden">Actions</span></th></tr></thead>
                <tbody>
                  {categories.map((c) => (
                    <tr key={c.id}>
                      <td className="code">{c.code}</td>
                      <td>{c.name}</td>
                      <td className="numeric-cell">{subcategories.filter((s) => s.categoryId === c.id).length}</td>
                      <td>{c.defaultDepartmentId ? departmentName.get(c.defaultDepartmentId) ?? 'Unknown' : 'None (Central Triage)'}</td>
                      <td><ActivePill active={c.active} /></td>
                      <td className="action-cell"><button type="button" className="btn2 btn-sm" aria-label={`Edit category ${c.name}`}
                        onClick={() => { setNotice(null); setEditor({ category: c }) }}>Edit</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {!categories.length && <EmptyState title="No categories found."/>}
            </div>
            <p className="hint">A category without a default department sends its complaints to Central Triage.</p>
            {editor && (
              <Modal title={editor.category ? `Edit category ${editor.category.name}` : 'Add category'} onClose={() => setEditor(null)}>
                <CategoryForm category={editor.category} departments={departments} onSaved={saved} onCancel={() => setEditor(null)} />
              </Modal>
            )}
          </>
        )
      })()}
    </>
  )
}
