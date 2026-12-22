import { useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { breadcrumb, initials, NAV, primaryRole, ROLE_LABEL, type NavItem } from './navConfig'

function NavEntry({ item }: { item: NavItem }) {
  if (!item.to) {
    return (
      <span className="nav soon" aria-disabled="true">
        {item.icon} &nbsp; {item.label}<span className="soon-tag">Soon</span>
      </span>
    )
  }
  return (
    <NavLink to={item.to} end={item.to === '/'} className={({ isActive }) => (isActive ? 'nav active' : 'nav')}>
      {item.icon} &nbsp; {item.label}
    </NavLink>
  )
}

/** Authenticated layout (design frame SHR-01): role sidebar, breadcrumb, notifications placeholder and user chip. */
export default function AppShell() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [menuOpen, setMenuOpen] = useState(false)

  useEffect(() => setMenuOpen(false), [pathname])

  const role = primaryRole(user?.roles ?? [])
  const config = NAV[role]
  const displayName = user?.displayName ?? user?.email ?? ''

  function signOut() {
    // Leave the protected area first so the session change cannot bounce the user to the login page.
    navigate('/signed-out', { replace: true })
    void logout()
  }

  return (
    <>
      <a className="skip-link" href="#content">Skip to content</a>
      <aside className={menuOpen ? 'side open' : 'side'} aria-label="Main navigation">
        <div className="brand">◈ CivicConnect</div>
        <div className="subbrand">{config.workspace}</div>
        {config.items.map((item) => <NavEntry key={item.label} item={item} />)}
        <div className="navgroup">{config.groupLabel}</div>
        {config.account.map((item) => <NavEntry key={item.label} item={item} />)}
        <button type="button" className="nav" onClick={signOut}>↪ &nbsp; Sign out</button>
        <div className="side-foot">Demo portal · Not an official government site</div>
      </aside>

      <main id="content" className="main">
        <div className="top">
          <button type="button" className="icon-btn menu-btn" aria-expanded={menuOpen} aria-label="Menu"
            onClick={() => setMenuOpen((open) => !open)}>☰</button>
          <div className="crumb">{breadcrumb(pathname, role)}</div>
          <div className="user">
            <button type="button" className="icon-btn" disabled title="Notifications arrive in a later release" aria-label="Notifications (not available yet)">◔</button>
            <span className="avatar" aria-hidden="true">{initials(displayName)}</span>
            <span className="who"><b>{displayName}</b><br /><span className="tag">{ROLE_LABEL[role]}</span></span>
          </div>
        </div>
        <Outlet />
      </main>
    </>
  )
}
