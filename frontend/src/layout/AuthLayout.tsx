import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

const POINTS = ['Submit a complaint in minutes', 'Track progress with a reference ID', 'Review the resolution']

/** Split screen used by every signed-out page (design frames AUTH-001 to AUTH-009). */
export default function AuthLayout({ children, headline = 'Report local issues. Follow every step.', showDisclosure = false }: { children: ReactNode; headline?: string; showDisclosure?: boolean }) {
  return (
    <div className="authwrap">
      <aside className="authL">
        <Link to="/" className="brand" style={{ display: 'block', textDecoration: 'none' }}>◈ CivicConnect</Link>
        <div className="subbrand">Citizen services portal</div>
        <h2>{headline}</h2>
        <ul>{POINTS.map((point) => <li key={point}>✓ &nbsp; {point}</li>)}</ul>
      </aside>
      <main className="authR">
        <div className="authcard">{children}{showDisclosure&&<p className="auth-disclosure">Independent demonstration project · Synthetic data only. <Link to="/about">About</Link></p>}</div>
      </main>
    </div>
  )
}
