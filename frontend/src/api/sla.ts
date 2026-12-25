import { apiFetch } from './http'
import type { ComplaintDetail, ComplaintView } from './workflow'

export type SlaState = 'ON_TRACK' | 'APPROACHING' | 'BREACHED' | 'PAUSED' | 'MET' | 'STOPPED'
export interface SlaPause { startedAt: string; endedAt?: string; reason: string }
export interface Escalation { level: number; trigger: string; reason: string; at: string }
export interface SlaView {
  cycle: number; legacy: boolean; startedAt: string; priority?: string; policyVersion: number
  responseTargetMinutes: number; resolutionTargetMinutes: number; responseDueAt: string; resolutionDueAt?: string
  firstResponseAt?: string; stoppedAt?: string; responseState: SlaState; resolutionState: SlaState
  responseElapsedSeconds: number; resolutionElapsedSeconds: number; paused: boolean; escalationLevel: number
  timeZone: string; pauses: SlaPause[]; escalations: Escalation[]
}
export interface MonitorRow {
  id: string; reference: string; title: string; status: string; priority: string; department: string
  responseDueAt: string; resolutionDueAt?: string; level: number; paused: boolean; cycle: number; legacy: boolean
  responseState: SlaState; resolutionState: SlaState
}
export type SlaFilter = 'ALL' | 'APPROACHING' | 'BREACHED' | 'ESCALATED' | 'PAUSED'
export interface MonitorPage { items: MonitorRow[]; page: number; hasNext: boolean; approaching: number; breached: number; escalated: number; paused: number }
export interface Policy {
  id: string; version: number; priority: string; responseMinutes: number; resolutionMinutes: number
  pauseOnWaiting: boolean; warningPercent: number; level2Percent: number
}
export interface CalendarConfig { id: string; version: number; zone: string; workingDays: number[]; opening: string; closing: string; holidays: string[] }
export interface SlaConfiguration { policies: Policy[]; calendar: CalendarConfig }

const complaint = (id: string) => '/api/v1/complaints/' + encodeURIComponent(id)
export const complaintSla = (id: string, view: ComplaintView) => apiFetch<SlaView | undefined>(complaint(id) + '/sla?view=' + view)
export const monitorSla = (view: ComplaintView, filter: SlaFilter, page: number) =>
  apiFetch<MonitorPage>('/api/v1/sla/monitor?' + new URLSearchParams({ view, filter, page: String(page) }))
export const escalateSla = (id: string, version: number, reason: string) =>
  apiFetch<SlaView>(complaint(id) + '/sla/escalate', { method: 'POST', body: { version, reason } })
export const changePriority = (id: string, version: number, priority: string, reason: string) =>
  apiFetch<ComplaintDetail>(complaint(id) + '/priority', { method: 'POST', body: { version, priority, reason } })
export const slaConfig = () => apiFetch<SlaConfiguration>('/api/v1/admin/sla/config')
export const saveSlaPolicy = (policy: Policy) => apiFetch<SlaConfiguration>('/api/v1/admin/sla/policies/' + encodeURIComponent(policy.id), {
  method: 'PUT', body: { version: policy.version, responseMinutes: policy.responseMinutes, resolutionMinutes: policy.resolutionMinutes,
    pauseOnWaiting: policy.pauseOnWaiting, warningPercent: policy.warningPercent, level2Percent: policy.level2Percent }
})
export const saveSlaCalendar = (calendar: CalendarConfig) => apiFetch<SlaConfiguration>('/api/v1/admin/sla/calendar', {
  method: 'PUT', body: { version: calendar.version, zone: calendar.zone, workingDays: calendar.workingDays,
    opening: calendar.opening, closing: calendar.closing, holidays: calendar.holidays }
})
