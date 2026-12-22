import type { ReactNode } from 'react'

/** Eyebrow, title and description block used at the top of every page (design: .eyebrow / .h1 / .muted). */
export default function PageHeader({ eyebrow, title, subtitle, actions }: { eyebrow: string; title: string; subtitle?: string; actions?: ReactNode }) {
  return (
    <header className="toolbar" style={{ alignItems: 'flex-start' }}>
      <div>
        <div className="eyebrow">{eyebrow}</div>
        <h1 className="h1">{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      {actions && <div>{actions}</div>}
    </header>
  )
}
