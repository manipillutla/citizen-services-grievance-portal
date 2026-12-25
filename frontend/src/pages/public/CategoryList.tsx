import { Link } from 'react-router-dom'
import { fetchPublicCatalogue, type CatalogueCategory } from '../../api/catalogue'
import { useLoad } from '../../forms/useLoad'

const ICONS = ['▤', '♻', '◒', '✦', '≈', '⌂', '▦']

/** Loads the live catalogue for the public pages; shows a clear message and a retry if it cannot be loaded. */
export function useCatalogue() {
  return useLoad(fetchPublicCatalogue)
}

export function CatalogueState({ state, reload, children }: {
  state: ReturnType<typeof useCatalogue>['state']; reload: () => void; children: (categories: CatalogueCategory[]) => React.ReactNode
}) {
  if (state.status === 'loading') return <p role="status">Loading categories…</p>
  if (state.status === 'error') {
    return (
      <div className="alert err" role="alert">
        We couldn’t load the list of categories right now. <button type="button" className="btn2 btn-sm" onClick={reload}>Try again</button>
      </div>
    )
  }
  if (state.data.length === 0) return <p className="muted">No categories are available at the moment.</p>
  return <>{children(state.data)}</>
}

export function CategoryCards({ categories, limit, action }: { categories: CatalogueCategory[]; limit?: number; action?: boolean }) {
  return (
    <div className="pgrid">
      {categories.slice(0, limit).map((c, i) => (
        <article key={c.id} className="card">
          <div className="icon" aria-hidden="true">{ICONS[i % ICONS.length]}</div>
          <h3>{c.name}</h3>
          <p className="muted" style={{ fontSize: 12, margin: 0 }}>{c.subcategories.slice(0, 3).map((s) => s.name).join(' · ') || 'No subcategories yet'}</p>
          {action && <Link to="/services" className="btn2 btn-sm" style={{ alignSelf: 'flex-start' }} aria-label={`View details for ${c.name}`}>View details</Link>}
        </article>
      ))}
    </div>
  )
}
