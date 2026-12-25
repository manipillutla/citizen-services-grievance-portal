import { useState } from 'react'
import { listCategories, listPriorityPolicies, listSubcategories, type SubcategoryAdmin } from '../../api/admin'
import Modal from '../../components/Modal'
import PageHeader from '../../components/PageHeader'
import { ActivePill } from '../../components/Pill'
import RouteTabs from '../../components/RouteTabs'
import { useLoad } from '../../forms/useLoad'
import { CATALOGUE_TABS } from './AdminCategoriesPage'
import SubcategoryForm from './forms/SubcategoryForm'

async function loadSubcategoriesPage() {
  const [categories, subcategories, policies] = await Promise.all([listCategories(), listSubcategories(), listPriorityPolicies()])
  return { categories, subcategories, policies }
}

type Editor = { subcategory?: SubcategoryAdmin } | null

/** Frame ADM-008 (subcategory management). */
export default function AdminSubcategoriesPage() {
  const { state, reload } = useLoad(loadSubcategoriesPage)
  const [editor, setEditor] = useState<Editor>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [filter, setFilter] = useState('')

  function saved() {
    setEditor(null)
    setNotice('Subcategory saved.')
    reload()
  }

  return (
    <>
      <PageHeader eyebrow="Catalogue" title="Subcategory management"
        subtitle="Subcategories drive the complaint form: guidance text, extra questions and the starting priority." />
      <RouteTabs items={CATALOGUE_TABS} label="Catalogue sections" />

      {notice && <p role="status" className="banner banner-success">{notice}</p>}
      {state.status === 'loading' && <p role="status">Loading the catalogue…</p>}
      {state.status === 'error' && <p role="alert" className="banner banner-error">{state.message}</p>}
      {state.status === 'ready' && (() => {
        const { categories, subcategories, policies } = state.data
        const categoryName = new Map(categories.map((c) => [c.id, c.name]))
        const policyName = new Map(policies.map((p) => [p.id, p.name]))
        const visible = filter ? subcategories.filter((s) => s.categoryId === filter) : subcategories
        return (
          <>
            <div className="toolbar">
              <div className="filters" style={{ margin: 0 }}>
                <label htmlFor="category-filter" className="visually-hidden">Filter by category</label>
                <select id="category-filter" value={filter} onChange={(e) => setFilter(e.target.value)}>
                  <option value="">All categories</option>
                  {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </div>
              <button type="button" className="btn" onClick={() => { setNotice(null); setEditor({}) }}>＋ Add subcategory</button>
            </div>
            <div className="table-wrap">
              <table className="table">
                <caption className="visually-hidden">Subcategories</caption>
                <thead><tr><th scope="col">Code</th><th scope="col">Subcategory</th><th scope="col">Category</th><th scope="col">Base priority</th><th scope="col">Status</th><th scope="col" className="action-header"><span className="visually-hidden">Actions</span></th></tr></thead>
                <tbody>
                  {visible.length === 0 && <tr><td className="empty-cell" colSpan={6}>No subcategories match this filter.</td></tr>}
                  {visible.map((s) => (
                    <tr key={s.id}>
                      <td className="code">{s.code}</td>
                      <td>{s.name}</td>
                      <td>{categoryName.get(s.categoryId) ?? 'Unknown'}</td>
                      <td>{policyName.get(s.priorityPolicyId) ?? 'Unknown'}</td>
                      <td><ActivePill active={s.active} /></td>
                      <td className="action-cell"><button type="button" className="btn2 btn-sm" aria-label={`Edit subcategory ${s.name}`}
                        onClick={() => { setNotice(null); setEditor({ subcategory: s }) }}>Edit</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {editor && (
              <Modal title={editor.subcategory ? `Edit subcategory ${editor.subcategory.name}` : 'Add subcategory'} onClose={() => setEditor(null)}>
                <SubcategoryForm subcategory={editor.subcategory} categories={categories} defaultCategoryId={filter || undefined}
                  policies={policies} onSaved={saved} onCancel={() => setEditor(null)} />
              </Modal>
            )}
          </>
        )
      })()}
    </>
  )
}
