import { apiFetch } from './http'

export interface Staff {
  id: string
  email: string
  role: 'OFFICER' | 'MANAGER'
  departmentId: string
  departmentName: string
  accountStatus: string
}
export interface StaffPage { items: Staff[]; page: number; size: number; hasNext: boolean }
export interface CreateStaff { email: string; password: string; role: Staff['role']; departmentId: string }
export const listStaff = (page: number) => apiFetch<StaffPage>(`/api/v1/admin/staff?page=${page}&size=20`)
export const createStaff = (data: CreateStaff) => apiFetch<Staff>('/api/v1/admin/staff', { method: 'POST', body: data })
