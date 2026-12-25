import { Link, useLocation } from 'react-router-dom'

const tabs = [
  ['Profile', '/profile', 'profile'],
  ['Change password', '/profile?tab=password', 'password'],
  ['Active sessions', '/sessions', 'sessions'],
  ['Browser alerts', '/profile?tab=alerts', 'alerts'],
] as const
export function accountTab(pathname: string, search: string) {
  if (pathname === '/sessions') return 'sessions'
  const tab = new URLSearchParams(search).get('tab')
  return tab === 'password' || tab === 'alerts' ? tab : 'profile'
}
export default function AccountSettingsTabs() {
  const { pathname, search } = useLocation()
  const active = accountTab(pathname, search)
  return <nav className="account-tabs" aria-label="Account settings sections">{tabs.map(([label, to, key]) =>
    <Link key={key} to={to} aria-current={active === key ? 'page' : undefined}>{label}</Link>
  )}</nav>
}
