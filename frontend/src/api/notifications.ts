import { apiFetch } from './http'
export interface NotificationItem { id: string; complaintId: string; eventType: string; preview: string; createdAt: string; readAt?: string }
export interface Inbox { items: NotificationItem[]; unreadCount: number; page: number; hasNext: boolean }
export const notifications = (unread: boolean, page: number) => apiFetch<Inbox>('/api/v1/notifications?unread=' + unread + '&page=' + page + '&size=20')
export const markRead = (id: string) => apiFetch<void>('/api/v1/notifications/' + encodeURIComponent(id) + '/read', { method: 'POST' })
export const markAllRead = () => apiFetch<void>('/api/v1/notifications/read-all', { method: 'POST' })
