/**
 * Sidebar structure per role, copied from the design pack (frame SHR-01 and the four dashboards).
 * Items without a route are designed but not built yet; they are shown dimmed with a "Soon" tag.
 */
export type RoleKey = 'SUPER_ADMIN' | 'MANAGER' | 'OFFICER' | 'CITIZEN'

export interface NavItem {
  label: string
  icon: string
  to?: string
}

export interface RoleNav {
  workspace: string
  items: NavItem[]
  groupLabel: string
  account: NavItem[]
}

export const ROLE_ORDER: RoleKey[] = ['SUPER_ADMIN', 'MANAGER', 'OFFICER', 'CITIZEN']

export const ROLE_LABEL: Record<RoleKey, string> = {
  SUPER_ADMIN: 'Super Admin',
  MANAGER: 'Department Manager',
  OFFICER: 'Officer',
  CITIZEN: 'Citizen',
}

export const NAV: Record<RoleKey, RoleNav> = {
  CITIZEN: {
    workspace: 'Citizen services portal',
    items: [
      { icon: '▦', label: 'Overview', to: '/' },
      { icon: '＋', label: 'New complaint' },
      { icon: '◷', label: 'My complaints' },
      { icon: '◔', label: 'Notifications' },
      { icon: '♧', label: 'Service directory' },
      { icon: '♧', label: 'Help & support' },
    ],
    groupLabel: 'ACCOUNT',
    account: [{ icon: '⚙', label: 'Profile settings' }],
  },
  OFFICER: {
    workspace: 'Officer workspace',
    items: [
      { icon: '▦', label: 'My work queue', to: '/' },
      { icon: '▤', label: 'Assigned complaints' },
      { icon: '◷', label: 'SLA watch' },
      { icon: '✉', label: 'Citizen messages' },
      { icon: '◷', label: 'Work history' },
      { icon: '◔', label: 'Notifications' },
    ],
    groupLabel: 'WORKSPACE',
    account: [{ icon: '♧', label: 'Knowledge base' }, { icon: '⚙', label: 'My profile' }],
  },
  MANAGER: {
    workspace: 'Department manager',
    items: [
      { icon: '▦', label: 'Department overview', to: '/' },
      { icon: '▤', label: 'Complaint register' },
      { icon: '♧', label: 'Team & assignments' },
      { icon: '◷', label: 'SLA performance' },
      { icon: '▲', label: 'Escalations' },
      { icon: '▥', label: 'Reports & analytics' },
      { icon: '◔', label: 'Notifications' },
    ],
    groupLabel: 'ACCOUNT',
    account: [{ icon: '⚙', label: 'My profile' }],
  },
  SUPER_ADMIN: {
    workspace: 'Platform administration',
    items: [
      { icon: '▦', label: 'System overview', to: '/' },
      { icon: '♙', label: 'User management' },
      { icon: '▤', label: 'Departments', to: '/admin/departments' },
      { icon: '♧', label: 'Categories & routing', to: '/admin/catalogue' },
      { icon: '◷', label: 'Priority & SLA' },
      { icon: '✉', label: 'Notification templates' },
      { icon: '▤', label: 'Complaint access' },
      { icon: '▥', label: 'Audit logs' },
    ],
    groupLabel: 'PLATFORM',
    account: [{ icon: '⚙', label: 'My profile' }],
  },
}

export function primaryRole(roles: string[]): RoleKey {
  return ROLE_ORDER.find((role) => roles.includes(role)) ?? 'CITIZEN'
}

const CRUMBS: Record<string, string[]> = {
  '/admin/departments': ['Administration', 'Departments'],
  '/admin/catalogue/categories': ['Administration', 'Categories & routing', 'Categories'],
  '/admin/catalogue/subcategories': ['Administration', 'Categories & routing', 'Subcategories'],
}

export function breadcrumb(pathname: string, role: RoleKey): string {
  const trail = CRUMBS[pathname] ?? [NAV[role].items[0].label]
  return [NAV[role].workspace, ...trail].join(' / ')
}

export function initials(nameOrEmail: string): string {
  const parts = nameOrEmail.replace(/@.*/, '').split(/[\s._-]+/).filter(Boolean)
  return ((parts[0]?.[0] ?? '?') + (parts[1]?.[0] ?? '')).toUpperCase()
}
