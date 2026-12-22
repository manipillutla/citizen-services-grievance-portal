import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './auth/ProtectedRoute'
import RoleRoute from './auth/RoleRoute'
import AppShell from './layout/AppShell'
import AdminCategoriesPage from './pages/admin/AdminCategoriesPage'
import AdminDepartmentsPage from './pages/admin/AdminDepartmentsPage'
import AdminSubcategoriesPage from './pages/admin/AdminSubcategoriesPage'
import DashboardPage from './pages/DashboardPage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import RegisterSuccessPage from './pages/RegisterSuccessPage'
import SignedOutPage from './pages/SignedOutPage'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/register/success" element={<RegisterSuccessPage />} />
      <Route path="/signed-out" element={<SignedOutPage />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<AppShell />}>
          <Route path="/" element={<DashboardPage />} />
          <Route element={<RoleRoute roles={['SUPER_ADMIN']} />}>
            <Route path="/admin" element={<Navigate to="/admin/departments" replace />} />
            <Route path="/admin/departments" element={<AdminDepartmentsPage />} />
            <Route path="/admin/catalogue" element={<Navigate to="/admin/catalogue/categories" replace />} />
            <Route path="/admin/catalogue/categories" element={<AdminCategoriesPage />} />
            <Route path="/admin/catalogue/subcategories" element={<AdminSubcategoriesPage />} />
          </Route>
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
