import type { ReactNode } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

const LINKS = [
  { to: '/services', label: 'Service directory' },
  { to: '/how-it-works', label: 'How it works' },
  { to: '/faq', label: 'FAQ' },
  { to: '/about', label: 'About' },
  { to: '/contact', label: 'Help & support' },
]

/** Header tabs and footer shared by every page a visitor can open before logging in (frames PUB-001 to PUB-009). */
export default function PublicLayout({ children }: { children?: ReactNode }) {
  const { status } = useAuth()
  const signedIn = status === 'authenticated'
  return (
    <>
      <a className="skip-link" href="#content">Skip to content</a>
      <header className="pnav">
        <Link to="/" className="plogo">◈ CivicConnect</Link>
        <nav className="links" aria-label="Public site">
          {LINKS.map((l) => <NavLink key={l.to} to={l.to} className={({ isActive }) => (isActive ? 'on' : undefined)}>{l.label}</NavLink>)}
        </nav>
        <div className="actions">
          {signedIn ? (
            <Link className="btn" to="/">My workspace</Link>
          ) : (
            <>
              <Link className="btn2" to="/login">Log in</Link>
              <Link className="btn" to="/register">Register</Link>
            </>
          )}
        </div>
      </header>
      <main id="content">{children ?? <Outlet />}</main>
      <footer className="pfoot">
        <div><b>◈ CivicConnect</b><br />Independent demonstration project · Synthetic data only.</div>
        <nav aria-label="Footer">
          <Link to="/privacy">Privacy</Link><Link to="/terms">Terms</Link><Link to="/faq">FAQ</Link><Link to="/contact">Help & support</Link>
        </nav>
      </footer>
    </>
  )
}
