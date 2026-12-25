/** Role-specific navigation aligned with the approved V2.1 design pack. */
export type RoleKey = 'SUPER_ADMIN' | 'MANAGER' | 'OFFICER' | 'CITIZEN'
export interface NavItem { label: string; icon: string; to: string; aliases?: string[] }
export interface NavGroup { label: string; items: NavItem[] }
export interface RoleNav { workspace: string; items: NavItem[]; groups?: NavGroup[] }
export const ROLE_ORDER: RoleKey[] = ['SUPER_ADMIN', 'MANAGER', 'OFFICER', 'CITIZEN']
export const ROLE_LABEL: Record<RoleKey, string> = { SUPER_ADMIN: 'Super Admin', MANAGER: 'Department Manager', OFFICER: 'Officer', CITIZEN: 'Citizen' }
export const DASHBOARD: NavItem = { icon: '▦', label: 'Dashboard', to: '/' }
export const ACCOUNT: NavItem = { icon: '⚙', label: 'Account settings', to: '/profile', aliases: ['/sessions'] }
const notifications: NavItem = { icon: '◔', label: 'Notifications', to: '/notifications' }

export const NAV: Record<RoleKey, RoleNav> = {
  CITIZEN: { workspace: 'Citizen services portal', items: [
    { icon: '＋', label: 'New complaint', to: '/complaints/new' },
    { icon: '▤', label: 'My complaints', to: '/complaints' },
    notifications,
    { icon: '♧', label: 'Service directory', to: '/services', aliases: ['/categories'] },
    { icon: 'ⓘ', label: 'Help & support', to: '/contact', aliases: ['/faq'] },
  ] },
  OFFICER: { workspace: 'Officer workspace', items: [
    { icon: '▤', label: 'Assigned complaints', to: '/officer/complaints' },
    { icon: '◷', label: 'SLA watch', to: '/officer/sla' },
    { icon: '◷', label: 'Work history', to: '/officer/history' },
    notifications,
  ] },
  MANAGER: { workspace: 'Department manager', items: [
    { icon: '▤', label: 'Complaint register', to: '/manager/complaints' },
    { icon: '♙', label: 'Team workload', to: '/manager/reports?view=team' },
    { icon: '◷', label: 'SLA monitoring', to: '/manager/sla' },
    { icon: '▲', label: 'Escalations', to: '/manager/escalations' },
    { icon: '▥', label: 'Reports', to: '/manager/reports' },
    notifications,
  ] },
  SUPER_ADMIN: { workspace: 'Platform administration', items: [], groups: [
    { label: 'Administration', items: [
      { icon: '♙', label: 'User management', to: '/admin/staff', aliases: ['/admin/accounts'] },
      { icon: '▤', label: 'Departments', to: '/admin/departments' },
      { icon: '♧', label: 'Categories & routing', to: '/admin/catalogue' },
      { icon: '◷', label: 'Priority & SLA policies', to: '/admin/sla', aliases: ['/admin/priority'] },
      { icon: '✉', label: 'Notification settings', to: '/admin/notification-settings', aliases: ['/admin/demo-mail'] },
    ] },
    { label: 'Operations', items: [
      { icon: '▤', label: 'Complaints', to: '/admin/complaints' },
      { icon: '✉', label: 'Support requests', to: '/admin/support' },
      { icon: '▥', label: 'Reports', to: '/admin/reports' },
      { icon: '▲', label: 'SLA monitoring', to: '/admin/sla-monitor' },
      { icon: '▥', label: 'Audit logs', to: '/admin/audit' },
      notifications,
    ] },
  ] },
}
export function primaryRole(roles: string[]): RoleKey {
  return ROLE_ORDER.find(role => roles.includes(role)) ?? 'CITIZEN'
}
/** Query-aware selection for manager views and nested admin/account routes. */
export function isNavActive(item: NavItem, pathname: string, search = ''): boolean {
  const [path, query] = item.to.split('?')
  if (path === '/') return pathname === '/'
  if (path === '/complaints' && pathname === '/complaints/new') return false
  if (path === '/manager/reports') {
    return pathname === path && (new URLSearchParams(search).get('view') === 'team') === Boolean(query)
  }
  return [path, ...(item.aliases ?? [])].some(p => pathname === p || pathname.startsWith(p + '/'))
}
const CRUMBS: Record<string, string[]> = {
  '/sessions': ['Account settings', 'Active sessions'],
  '/profile': ['Account settings'],
  '/admin/notification-settings': ['Administration', 'Notification settings'],
  '/admin/support': ['Operations', 'Support requests'],
  '/notifications': ['Notifications'],
  '/officer/history': ['Work history'],
  '/manager/reports': ['Reports'],
  '/admin/reports': ['Operations', 'Reports'],
  '/officer/sla': ['SLA watch'],
  '/manager/sla': ['SLA monitoring'],
  '/manager/escalations': ['Escalations'],
  '/admin/priority': ['Administration', 'Priority policies'],
  '/admin/catalogue': ['Administration', 'Categories & routing'],
  '/admin/catalogue/routing': ['Administration', 'Categories & routing', 'Routing rules'],
  '/admin/sla': ['Administration', 'Priority & SLA policies'],
  '/admin/sla-monitor': ['Operations', 'SLA monitoring'],
  '/admin/complaints': ['Operations', 'Complaints'],
  '/admin/audit': ['Operations', 'Audit logs'],
  '/complaints': ['My complaints'],
  '/officer/complaints': ['Assigned complaints'],
  '/manager/complaints': ['Complaint register'],
  '/complaints/new': ['New complaint'],
  '/admin/demo-mail': ['Administration', 'Local demo mail'],
  '/admin/accounts': ['Administration', 'All accounts'],
  '/admin/staff': ['Administration', 'Staff accounts'],
  '/admin/departments': ['Administration', 'Departments'],
  '/admin/catalogue/categories': ['Administration', 'Categories & routing', 'Categories'],
  '/admin/catalogue/subcategories': ['Administration', 'Categories & routing', 'Subcategories'],
  '/services': ['Service directory'], '/contact': ['Help & support'], '/faq': ['FAQ'],
  '/about': ['About'], '/terms': ['Terms'], '/privacy': ['Privacy'], '/how-it-works': ['How it works'],
}
export function breadcrumb(pathname: string, role: RoleKey, search = ''): string {
  const parent = pathname.slice(0, pathname.lastIndexOf('/'))
  const trail = pathname === '/manager/reports' && new URLSearchParams(search).get('view') === 'team'
    ? ['Team workload'] : CRUMBS[pathname] ?? (CRUMBS[parent] ? [...CRUMBS[parent], 'Complaint details'] : ['Dashboard'])
  return [NAV[role].workspace, ...trail].join(' / ')
}
export function initials(nameOrEmail: string): string {
  const parts = nameOrEmail.replace(/@.*/, '').split(/[\s._-]+/).filter(Boolean)
  return ((parts[0]?.[0] ?? '?') + (parts[1]?.[0] ?? '')).toUpperCase()
}
