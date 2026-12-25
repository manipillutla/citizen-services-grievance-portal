import { useAuth } from '../auth/AuthContext'
import LandingPage from '../pages/public/LandingPage'
import DashboardPage from '../pages/DashboardPage'
import AppShell from './AppShell'
import PublicLayout from './PublicLayout'

/** One persistent shell across authenticated routes, including public information pages. */
export function WorkspaceLayout() {
  const { status } = useAuth()
  if (status === 'loading') return <p role="status" className="page-status">Loading…</p>
  return status === 'authenticated' ? <AppShell/> : <PublicLayout/>
}
export default function HomeGate() {
  const { status } = useAuth()
  return status === 'authenticated' ? <DashboardPage/> : <LandingPage/>
}
