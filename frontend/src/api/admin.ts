import { apiFetch } from './http'

export interface Department {
  id: string
  code: string
  name: string
  description: string | null
  contactEmail: string | null
  triage: boolean
  active: boolean
}

export interface CreateDepartmentInput {
  code: string
  name: string
  description?: string
  contactEmail?: string
}

export interface UpdateDepartmentInput {
  name?: string
  description?: string
  contactEmail?: string
  active?: boolean
}

export interface CategoryAdmin {
  id: string
  code: string
  name: string
  description: string | null
  sortOrder: number
  active: boolean
  defaultDepartmentId: string | null
}

export interface CreateCategoryInput {
  code: string
  name: string
  description?: string
  sortOrder?: number
  defaultDepartmentId?: string
}

export interface UpdateCategoryInput {
  name?: string
  description?: string
  sortOrder?: number
  active?: boolean
  defaultDepartmentId?: string
  clearDefaultDepartment?: boolean
}

export interface SubcategoryAdmin {
  id: string
  categoryId: string
  code: string
  name: string
  description: string | null
  formGuidance: string | null
  sortOrder: number
  priorityPolicyId: string
  emergencyGuidanceRequired: boolean
  askSafetyRisk: boolean
  askMultipleLocations: boolean
  askFacilityOutage: boolean
  active: boolean
}

export interface SubcategoryFlags {
  emergencyGuidanceRequired?: boolean
  askSafetyRisk?: boolean
  askMultipleLocations?: boolean
  askFacilityOutage?: boolean
}

export interface CreateSubcategoryInput extends SubcategoryFlags {
  categoryId: string
  code: string
  name: string
  description?: string
  formGuidance?: string
  sortOrder?: number
  priorityPolicyId: string
}

export interface UpdateSubcategoryInput extends SubcategoryFlags {
  name?: string
  description?: string
  formGuidance?: string
  sortOrder?: number
  priorityPolicyId?: string
  active?: boolean
}

export interface PriorityPolicy {
  id: string
  code: string
  name: string
  defaultPriority: 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT'
}

const ADMIN = '/api/v1/admin'

export const listDepartments = () => apiFetch<Department[]>(`${ADMIN}/departments`)
export const createDepartment = (input: CreateDepartmentInput) =>
  apiFetch<Department>(`${ADMIN}/departments`, { method: 'POST', body: input })
export const updateDepartment = (id: string, input: UpdateDepartmentInput) =>
  apiFetch<Department>(`${ADMIN}/departments/${id}`, { method: 'PATCH', body: input })

export const listCategories = () => apiFetch<CategoryAdmin[]>(`${ADMIN}/catalogue/categories`)
export const createCategory = (input: CreateCategoryInput) =>
  apiFetch<CategoryAdmin>(`${ADMIN}/catalogue/categories`, { method: 'POST', body: input })
export const updateCategory = (id: string, input: UpdateCategoryInput) =>
  apiFetch<CategoryAdmin>(`${ADMIN}/catalogue/categories/${id}`, { method: 'PATCH', body: input })

export const listSubcategories = () => apiFetch<SubcategoryAdmin[]>(`${ADMIN}/catalogue/subcategories`)
export const createSubcategory = (input: CreateSubcategoryInput) =>
  apiFetch<SubcategoryAdmin>(`${ADMIN}/catalogue/subcategories`, { method: 'POST', body: input })
export const updateSubcategory = (id: string, input: UpdateSubcategoryInput) =>
  apiFetch<SubcategoryAdmin>(`${ADMIN}/catalogue/subcategories/${id}`, { method: 'PATCH', body: input })

export const listPriorityPolicies = () => apiFetch<PriorityPolicy[]>(`${ADMIN}/priority-policies`)
