import type { ReactNode } from 'react'
import Icon, { type IconName } from './Icon'

export function RefreshButton({ onClick, label = 'Refresh' }: { onClick: () => void; label?: string }) {
  return <button type="button" className="btn2 btn-icon" aria-label={label} title={label} onClick={onClick}><Icon name="refresh"/></button>
}

/** The API exposes hasNext, not a total count. Never invent the number of pages. */
export function Pagination({ page, hasNext, onPage, summary, onRefresh, previousLabel = "Previous page", nextLabel = "Next page" }: {
  page: number; hasNext: boolean; onPage: (page: number) => void; summary?: string; onRefresh?: () => void; previousLabel?: string; nextLabel?: string
}) {
  const showPager = page > 0 || hasNext
  if (!showPager && !summary && !onRefresh) return null
  return <div className="list-footer">
    {summary && <span className="muted list-summary">{summary}</span>}
    <div className="list-footer-actions">
      {showPager && <nav className="pagination" aria-label="Pagination">
        <button type="button" className="btn2 btn-icon" aria-label={previousLabel} title={previousLabel} disabled={page === 0} onClick={() => onPage(page - 1)}><Icon name="left"/></button>
        <span aria-live="polite">Page {page + 1}</span>
        <button type="button" className="btn2 btn-icon" aria-label={nextLabel} title={nextLabel} disabled={!hasNext} onClick={() => onPage(page + 1)}><Icon name="right"/></button>
      </nav>}
      {onRefresh && <RefreshButton onClick={onRefresh}/>}
    </div>
  </div>
}
export function EmptyState({ title, children, icon = 'inbox', compact = false }: {
  title: string; children?: ReactNode; icon?: IconName; compact?: boolean
}) {
  return <div className={'empty-state' + (compact ? ' empty-compact' : '')} role="status">
    <Icon name={icon}/>
    <p className="empty-title">{title}</p>
    {children && <div className="muted">{children}</div>}
  </div>
}
