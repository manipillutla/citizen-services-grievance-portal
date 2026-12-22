import { Link, NavLink, Outlet } from 'react-router-dom'

const linkClass = ({ isActive }: { isActive: boolean }) => (isActive ? 'tab tab-active' : 'tab')

export default function AdminLayout() {
  return (
    <main className="app">
      <header className="app-header">
        <h1>Administration</h1>
        <Link to="/">Back to home</Link>
      </header>
      <nav aria-label="Administration sections" className="tabs">
        <NavLink to="/admin/departments" className={linkClass}>Departments</NavLink>
        <NavLink to="/admin/catalogue" className={linkClass}>Categories and subcategories</NavLink>
      </nav>
      <Outlet />
    </main>
  )
}
