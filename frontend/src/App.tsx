import AdminNotificationSettingsPage from './pages/admin/AdminNotificationSettingsPage'
import SessionsPage from './pages/SessionsPage'
import {AdminSupportPage} from './pages/public/SupportPanel'
import { ForgotPasswordPage, ResetPasswordPage, DemoMailPage } from './pages/PasswordResetPages'
import ReportsPage, { WorkHistoryPage } from './pages/reporting/ReportsPage'
import AdminAccountsPage from './pages/admin/AdminAccountsPage'
import AdminRoutingPage from './pages/admin/AdminRoutingPage'
import AdminPriorityPage from './pages/admin/AdminPriorityPage'
import ProfilePage from './pages/ProfilePage'
import SlaMonitorPage from './pages/sla/SlaMonitorPage'
import SlaConfigPage from './pages/sla/SlaConfigPage'
import AdminAuditPage from './pages/admin/AdminAuditPage'
import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './auth/ProtectedRoute'
import RoleRoute from './auth/RoleRoute'
import HomeGate, { WorkspaceLayout } from './layout/HomeGate'
import AdminStaffPage from './pages/admin/AdminStaffPage'
import AdminCategoriesPage from './pages/admin/AdminCategoriesPage'
import AdminDepartmentsPage from './pages/admin/AdminDepartmentsPage'
import AdminSubcategoriesPage from './pages/admin/AdminSubcategoriesPage'
import NewComplaintPage from './pages/complaint/NewComplaintPage'
import ComplaintQueuePage from './pages/workflow/ComplaintQueuePage'
import ComplaintDetailPage from './pages/workflow/ComplaintDetailPage'
import NotificationsPage from './pages/NotificationsPage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import RegisterSuccessPage from './pages/RegisterSuccessPage'
import { AboutPage, ContactPage, FaqPage, HowItWorksPage, PrivacyPage, ServicesPage, TermsPage } from './pages/public/InfoPages'
import SignedOutPage from './pages/SignedOutPage'

export default function App() {
  return (
    <Routes>
      <Route path="/forgot-password" element={<ForgotPasswordPage/>} />
      <Route path="/reset-password" element={<ResetPasswordPage/>} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/register/success" element={<RegisterSuccessPage />} />
      <Route path="/signed-out" element={<SignedOutPage />} />
      <Route element={<WorkspaceLayout />}>
        <Route path="/" element={<HomeGate />}/>
        <Route path="/about" element={<AboutPage />} />
        <Route path="/services" element={<ServicesPage />} />
        <Route path="/categories" element={<Navigate to="/services" replace />} />
        <Route path="/how-it-works" element={<HowItWorksPage />} />
        <Route path="/contact" element={<ContactPage />} />
        <Route path="/faq" element={<FaqPage />} />
        <Route path="/privacy" element={<PrivacyPage />} />
        <Route path="/terms" element={<TermsPage />} />
        <Route element={<ProtectedRoute />}>
          <Route path="/sessions" element={<SessionsPage/>} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route element={<RoleRoute roles={['CITIZEN']} />}>
            <Route path="/complaints/new" element={<NewComplaintPage />} />
            <Route path="/complaints" element={<ComplaintQueuePage view="CITIZEN" />} />
            <Route path="/complaints/:id" element={<ComplaintDetailPage view="CITIZEN" />} />
          </Route>
          <Route element={<RoleRoute roles={['OFFICER']} />}>
            <Route path="/officer/history" element={<WorkHistoryPage />} />
            <Route path="/officer/sla" element={<SlaMonitorPage view="OFFICER" />} />
            <Route path="/officer/complaints" element={<ComplaintQueuePage view="OFFICER" />} />
            <Route path="/officer/complaints/:id" element={<ComplaintDetailPage view="OFFICER" />} />
          </Route>
          <Route element={<RoleRoute roles={['MANAGER']} />}>
            <Route path="/manager/reports" element={<ReportsPage view="MANAGER"/>} />
            <Route path="/manager/sla" element={<SlaMonitorPage key="manager-sla" view="MANAGER" />} />
            <Route path="/manager/escalations" element={<SlaMonitorPage key="manager-escalations" view="MANAGER" initialFilter="ESCALATED" />} />
            <Route path="/manager/complaints" element={<ComplaintQueuePage view="MANAGER" />} />
            <Route path="/manager/complaints/:id" element={<ComplaintDetailPage view="MANAGER" />} />
          </Route>
          <Route element={<RoleRoute roles={['SUPER_ADMIN']} />}>
            <Route path="/admin" element={<Navigate to="/admin/departments" replace />} />
            <Route path="/admin/notification-settings" element={<AdminNotificationSettingsPage/>} />
            <Route path="/admin/support" element={<AdminSupportPage/>} />
            <Route path="/admin/reports" element={<ReportsPage view="SUPER_ADMIN"/>} />
            <Route path="/admin/priority" element={<AdminPriorityPage />} />
            <Route path="/admin/catalogue/routing" element={<AdminRoutingPage />} />
            <Route path="/admin/sla" element={<SlaConfigPage />} />
            <Route path="/admin/sla-monitor" element={<SlaMonitorPage view="SUPER_ADMIN" />} />
            <Route path="/admin/complaints" element={<ComplaintQueuePage view="SUPER_ADMIN" />} />
            <Route path="/admin/complaints/:id" element={<ComplaintDetailPage view="SUPER_ADMIN" />} />
            <Route path="/admin/demo-mail" element={<DemoMailPage/>} />
            <Route path="/admin/accounts" element={<AdminAccountsPage />} />
            <Route path="/admin/staff" element={<AdminStaffPage />} />
            <Route path="/admin/audit" element={<AdminAuditPage />} />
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
