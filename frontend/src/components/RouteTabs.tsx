import { NavLink } from 'react-router-dom'

export interface TabItem {
  to: string
  label: string
}

export default function RouteTabs({ items, label }: { items: TabItem[]; label: string }) {
  return (
    <nav className="tabs" aria-label={label}>
      {items.map((item) => (
        <NavLink key={item.to} to={item.to} className={({ isActive }) => (isActive ? 'tab active' : 'tab')}>
          {item.label}
        </NavLink>
      ))}
    </nav>
  )
}
