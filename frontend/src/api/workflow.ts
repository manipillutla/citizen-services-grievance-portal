import { apiFetch } from './http'

export type ComplaintView = 'CITIZEN' | 'OFFICER' | 'MANAGER' | 'SUPER_ADMIN'
export interface QueueItem {
  id: string
  referenceNumber: string
  title: string
  status: string
  priority: string
  categoryId: string
  categoryName: string
  departmentName: string
  departmentId?: string
  submittedAt: string
  updatedAt: string
  assigneeId?: string
  assigneeEmail?: string
  assignedAt?: string
  version: number
}
export interface QueuePage {
  items: QueueItem[]
  page: number
  size: number
  hasNext: boolean
}
export interface QueueFilters {
  q: string
  status: string
  priority: string
  categoryId: string
  unassigned: string
}
export interface ComplaintDetail {
  complaint: QueueItem
  description: string
  serviceLocation: string
  subcategoryName: string
  priorityReason?: string
  resolutionSummary?: string
  resolutionAction?: string
  resolvedAt?: string
  resolutionCycle?: number
  citizenReopenCount?: number
  closedAt?: string
}
export interface HistoryItem { fromStatus?: string; toStatus: string; publicNote?: string; createdAt: string }
export interface Officer { id: string; email: string }

const base = '/api/v1'
export function queue(view: ComplaintView, department: string | undefined, filters: QueueFilters, page: number) {
  const endpoint = view === 'CITIZEN' ? '/complaints/mine' : view === 'OFFICER' ? '/work-queue/mine' : view === 'SUPER_ADMIN' ? '/admin/complaints' : `/departments/${department}/queue`
  const params = new URLSearchParams({ page: String(page), size: '20' })
  for (const [key, value] of Object.entries(filters)) {
    if (value && (key !== 'priority' || view !== 'CITIZEN') && (key !== 'unassigned' || ['MANAGER','SUPER_ADMIN'].includes(view))) params.set(key, value)
  }
  return apiFetch<QueuePage>(base + endpoint + '?' + params)
}
const path = (id: string) => base + '/complaints/' + encodeURIComponent(id)
const viewQuery = (view: ComplaintView) => '?view=' + view
export const complaintDetail = (id: string, view: ComplaintView) => apiFetch<ComplaintDetail>(path(id) + viewQuery(view))
export const complaintHistory = (id: string, view: ComplaintView) => apiFetch<HistoryItem[]>(path(id) + '/history' + viewQuery(view))
export const eligibleOfficers = (department: string, view: ComplaintView = 'MANAGER') => apiFetch<Officer[]>(base + '/departments/' + encodeURIComponent(department) + '/officers?view=' + view)
export const assignComplaint = (id: string, officerId: string, version: number, reason: string, view: ComplaintView = 'MANAGER') =>
  apiFetch<ComplaintDetail>(path(id) + '/assignments' + viewQuery(view), { method: 'POST', body: { officerId, version, reason } })
export const transitionComplaint = (id: string, view: ComplaintView, version: number, status: string, publicNote?: string) =>
  apiFetch<ComplaintDetail>(path(id) + '/transitions' + viewQuery(view), { method: 'POST', body: { version, status, publicNote } })
export const resolveComplaint = (id: string, version: number, summary: string, actionTaken: string) =>
  apiFetch<ComplaintDetail>(path(id) + '/resolve', { method: 'POST', body: { version, summary, actionTaken } })

export function queuePath(view: ComplaintView) {
  return view === 'CITIZEN' ? '/complaints' : view === 'OFFICER' ? '/officer/complaints' : view === 'SUPER_ADMIN' ? '/admin/complaints' : '/manager/complaints'
}

export interface Message { id: string; authorRole: string; kind: string; body: string; createdAt: string }
export interface MessagePage { items: Message[]; hasNext: boolean }
export interface Clarification { id: string; previousStatus: string; dueDate?: string; question: string; requestedAt: string }
export interface Conversation { messages: MessagePage; clarification?: Clarification }
export interface Feedback { cycle: number; rating: number; comment?: string; submittedAt: string }
export interface FeedbackState { cycle: number; canSubmit: boolean; feedback?: Feedback }
export interface ResolutionCycle { cycle: number; summary: string; actionTaken: string; resolvedAt: string }
export interface Dashboard { statusCounts: Record<string, number>; recent: QueueItem[]; workload: { officerEmail: string; activeComplaints: number }[]; unassigned?: number; activeAccounts?: number; byDepartment?: Record<string, number>; byCategory?: Record<string, number> }
export const dashboard = (view: ComplaintView) => apiFetch<Dashboard>(base + '/dashboard?view=' + view)
export const conversation = (id: string, view: ComplaintView, page: number) => apiFetch<Conversation>(path(id) + '/messages' + viewQuery(view) + '&page=' + page)
export const internalNotes = (id: string, view: ComplaintView, page: number) => apiFetch<MessagePage>(path(id) + '/internal-notes' + viewQuery(view) + '&page=' + page)
export const postMessage = (id: string, view: ComplaintView, body: string, internal: boolean) =>
  apiFetch<void>(path(id) + (internal ? '/internal-notes' : '/messages') + viewQuery(view), { method: 'POST', body: { body } })
export const requestClarification = (id: string, view: ComplaintView, version: number, body: string, dueDate?: string) =>
  apiFetch<ComplaintDetail>(path(id) + '/clarification' + viewQuery(view), { method: 'POST', body: { version, body, dueDate } })
export const respondClarification = (id: string, view: ComplaintView, version: number, body: string) =>
  apiFetch<ComplaintDetail>(path(id) + (view === 'CITIZEN' ? '/clarification/reply' : '/clarification/resume') + viewQuery(view), { method: 'POST', body: { version, body } })
export const rejectComplaint = (id: string, view: ComplaintView, version: number, reasonCode: string, explanation: string) =>
  apiFetch<ComplaintDetail>(path(id) + '/reject' + viewQuery(view), { method: 'POST', body: { version, reasonCode, explanation } })
export const reopenComplaint = (id: string, view: ComplaintView, version: number, reason: string) =>
  apiFetch<ComplaintDetail>(path(id) + '/reopen' + viewQuery(view), { method: 'POST', body: { version, reason } })
export const resolutionHistory = (id: string, view: ComplaintView) => apiFetch<ResolutionCycle[]>(path(id) + '/resolutions' + viewQuery(view))
export const feedbackState = (id: string) => apiFetch<FeedbackState>(path(id) + '/feedback')
export const submitFeedback = (id: string, version: number, rating: number, comment: string) =>
  apiFetch<FeedbackState>(path(id) + '/feedback', { method: 'POST', body: { version, rating, comment } })
