import { useEffect, useId, useRef, useState } from 'react'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import Icon, { type IconName } from '../components/Icon'
import { useAuth } from '../auth/AuthContext'
import { usePortalAlerts } from './usePortalAlerts'
import { PortalAlertsContext } from './PortalAlertsContext'
import { ACCOUNT, DASHBOARD, breadcrumb, initials, isNavActive, NAV, primaryRole, ROLE_LABEL, ROLE_ORDER, type RoleKey, type NavItem, type NavGroup } from './navConfig'

const navIcons: Record<string, IconName> = { '▦':'dashboard', '⚙':'settings', '◔':'bell', '＋':'plus', '▤':'files', '♧':'catalogue', 'ⓘ':'help', '◷':'clock', '♙':'people', '▲':'warning', '▥':'chart', '✉':'mail' }

function NavEntry({ item }: { item: NavItem }) {
  const { pathname, search } = useLocation()
  const active = isNavActive(item, pathname, search)
  return <Link to={item.to} className={active ? 'nav active' : 'nav'} aria-current={active ? 'page' : undefined}>
    <span className="nav-icon"><Icon name={navIcons[item.icon] ?? 'files'}/></span>{item.label}
  </Link>
}

function NavAccordion({ group }: { group: NavGroup }) {
  const { pathname, search } = useLocation()
  const active = group.items.some(item => isNavActive(item, pathname, search))
  const [expanded, setExpanded] = useState(active)
  const id = useId()
  // Deep links and browser navigation reveal their own group; other groups stay as the user left them.
  useEffect(() => { if (active) setExpanded(true) }, [active, pathname, search])
  return <section className="nav-accordion">
    <button type="button" className={'navgroup-toggle' + (active ? ' contains-active' : '')} aria-expanded={expanded} aria-controls={id} onClick={() => setExpanded(x => !x)}>
      {group.label}<Icon className="nav-chevron" name={expanded ? "down" : "right"}/>
    </button>
    <div id={id} className="nav-subitems" hidden={!expanded}>{group.items.map(item => <NavEntry key={item.to} item={item} />)}</div>
  </section>
}

/** Role shell: pinned dashboard and account area, independently scrolling main navigation. */
export default function AppShell() {
  const { user, logout, workspace, selectWorkspace } = useAuth()
  const navigate = useNavigate()
  const { pathname, search } = useLocation()
  const alerts = usePortalAlerts(user?.id, pathname)
  const [menuOpen, setMenuOpen] = useState(false)
  const [accountOpen, setAccountOpen] = useState(false)
  const openButton = useRef<HTMLButtonElement>(null)
  const closeButton = useRef<HTMLButtonElement>(null)
  const accountMenu = useRef<HTMLDetailsElement>(null)
  useEffect(() => { setMenuOpen(false); setAccountOpen(false) }, [pathname, search])
  useEffect(() => {
    if (!menuOpen) return
    closeButton.current?.focus()
    const key = (event: KeyboardEvent) => {
      if (event.key === 'Escape') { setMenuOpen(false); openButton.current?.focus() }
      if (event.key === 'Tab' && window.matchMedia?.('(max-width: 900px)').matches) {
        const entries = Array.from(document.getElementById('workspace-navigation')?.querySelectorAll<HTMLElement>('a[href],button:not([disabled]),select') ?? []).filter(node => node.getClientRects().length > 0)
        if (!entries.length) return
        if (event.shiftKey && (document.activeElement === entries[0] || !entries.includes(document.activeElement as HTMLElement))) { event.preventDefault(); entries.at(-1)?.focus() }
        else if (!event.shiftKey && (document.activeElement === entries.at(-1) || !entries.includes(document.activeElement as HTMLElement))) { event.preventDefault(); entries[0].focus() }
      }
    }
    window.addEventListener('keydown', key)
    return () => window.removeEventListener('keydown', key)
  }, [menuOpen])

  useEffect(() => {
    function dismiss(event: PointerEvent) {
      if (accountMenu.current && !accountMenu.current.contains(event.target as Node)) setAccountOpen(false)
    }
    function escape(event: KeyboardEvent) {
      if (event.key === 'Escape' && accountMenu.current?.open) {
        setAccountOpen(false)
        accountMenu.current.querySelector('summary')?.focus()
      }
    }
    document.addEventListener('pointerdown', dismiss)
    document.addEventListener('keydown', escape)
    return () => { document.removeEventListener('pointerdown', dismiss); document.removeEventListener('keydown', escape) }
  }, [])

  const role = workspace ?? primaryRole(user?.roles ?? [])
  const config = NAV[role]
  const displayName = user?.displayName ?? user?.email ?? ''
  function closeMenu() { setMenuOpen(false); openButton.current?.focus() }
  function signOut() {
    navigate('/signed-out', { replace: true })
    void logout()
  }
  return <PortalAlertsContext.Provider value={alerts}>
    <a className="skip-link" href="#content">Skip to content</a>
    {menuOpen && <button className="menu-backdrop" type="button" aria-label="Close navigation backdrop" tabIndex={-1} onClick={closeMenu}/>}
    <aside id="workspace-navigation" className={menuOpen ? 'side open' : 'side'} aria-label="Main navigation" onClick={event => { if ((event.target as HTMLElement).closest('a')) setMenuOpen(false) }}>
      <div className="side-header">
        <div className="brand">◈ CivicConnect</div>
        <div className="subbrand">{config.workspace}</div>
        <button type="button" className="side-close" ref={closeButton} onClick={closeMenu} aria-label="Close navigation"><Icon name="close"/></button>
        {(user?.roles.length ?? 0) > 1 && selectWorkspace && <div className="field workspace-picker"><label htmlFor="workspace-picker">Workspace</label><select id="workspace-picker" value={role} onChange={e => { selectWorkspace(e.target.value as RoleKey); setMenuOpen(false); navigate('/') }}>{ROLE_ORDER.filter(r => user?.roles.includes(r)).map(r => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}</select></div>}
        <NavEntry item={DASHBOARD}/>
      </div>
      <nav className="side-navigation" aria-label={ROLE_LABEL[role] + ' navigation'} key={role}>
        {config.items.map(item => <NavEntry key={item.to} item={item}/>)}
        {config.groups?.map(group => <NavAccordion key={group.label} group={group}/>)}
      </nav>
      <div className="side-account">
        <div className="navgroup">Account</div>
        <NavEntry item={ACCOUNT}/>
        <button type="button" className="nav" onClick={signOut}><span className="nav-icon"><Icon name="logout"/></span>Sign out</button>
      </div>
    </aside>
    <main id="content" className="main">
      <div className="top">
        <button type="button" ref={openButton} className="icon-btn menu-btn" aria-expanded={menuOpen} aria-controls="workspace-navigation" aria-label="Menu" onClick={() => setMenuOpen(open => !open)}><Icon name="menu"/></button>
        <div className="crumb">{breadcrumb(pathname, role, search)}</div>
        <div className="user">
          <button type="button" className="icon-btn" title="Notifications" aria-label="Open notifications" onClick={() => navigate('/notifications')}><Icon name="bell"/>{alerts.unread !== null && alerts.unread > 0 && <span className="notification-count">{Math.min(alerts.unread, 99)}{alerts.unread > 99 ? '+' : ''}</span>}</button>
          <details className="account-menu" ref={accountMenu} open={accountOpen}>
            <summary aria-label="Account menu" aria-expanded={accountOpen} onClick={event => { event.preventDefault(); setAccountOpen(open => !open) }}><span className="avatar" aria-hidden="true">{initials(displayName)}</span><span className="who"><b>{displayName}</b><span className="tag">{ROLE_LABEL[role]}</span></span><Icon name="down" className="account-chevron"/></summary>
            <div className="card account-dropdown" hidden={!accountOpen}>
              <Link to="/profile" onClick={() => { setAccountOpen(false) }}><Icon name="settings"/>Account settings</Link>
              <Link to="/contact" onClick={() => { setAccountOpen(false) }}><Icon name="help"/>Help &amp; support</Link>
              <button className="account-signout" type="button" onClick={signOut}><Icon name="logout"/>Sign out</button>
            </div>
          </details>
        </div>
      </div>
      <Outlet/>
    </main>
  </PortalAlertsContext.Provider>
}
