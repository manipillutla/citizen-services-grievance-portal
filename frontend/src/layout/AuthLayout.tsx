import type { ReactNode } from 'react'

const POINTS = ['Submit a complaint in minutes', 'Track progress with a reference ID', 'Talk to the responsible team']

/** Split screen used by every signed-out page (design frames AUTH-001 to AUTH-009). */
export default function AuthLayout({ children, headline = 'Report local issues. Follow every step.' }: { children: ReactNode; headline?: string }) {
  return (
    <div className="authwrap">
      <aside className="authL">
        <div className="brand">◈ CivicConnect</div>
        <div className="subbrand">Citizen services portal</div>
        <h2>{headline}</h2>
        <ul>{POINTS.map((point) => <li key={point}>✓ &nbsp; {point}</li>)}</ul>
        <div className="demo-note">Demo portal · Not an official government site</div>
      </aside>
      <main className="authR">
        <div className="authcard">{children}</div>
      </main>
    </div>
  )
}
