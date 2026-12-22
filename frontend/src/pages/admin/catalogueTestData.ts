import type { CategoryAdmin, Department, PriorityPolicy, SubcategoryAdmin } from '../../api/admin'

const dept = (id: string, code: string, name: string, triage = false): Department => ({
  id, code, name, description: null, contactEmail: null, triage, active: true,
})

export const DEPARTMENTS = [dept('d1', 'ROADS', 'Roads and Engineering'), dept('d2', 'TRIAGE', 'Central Triage', true)]
export const POLICIES: PriorityPolicy[] = [
  { id: 'p1', code: 'PRIORITY_NORMAL', name: 'Normal base priority', defaultPriority: 'NORMAL' },
  { id: 'p2', code: 'PRIORITY_HIGH', name: 'High base priority', defaultPriority: 'HIGH' },
]
export const CATEGORIES: CategoryAdmin[] = [
  { id: 'c1', code: 'ROAD', name: 'Roads', description: null, sortOrder: 1, active: true, defaultDepartmentId: 'd1' },
  { id: 'c2', code: 'OLD', name: 'Old category', description: null, sortOrder: 2, active: false, defaultDepartmentId: null },
]
export const POTHOLE: SubcategoryAdmin = {
  id: 's1', categoryId: 'c1', code: 'ROAD_POTHOLE', name: 'Pothole', description: null, formGuidance: null, sortOrder: 1,
  priorityPolicyId: 'p1', emergencyGuidanceRequired: false, askSafetyRisk: true, askMultipleLocations: false,
  askFacilityOutage: false, active: true,
}
export const OLD_SUB: SubcategoryAdmin = { ...POTHOLE, id: 's2', categoryId: 'c2', code: 'OLD_ITEM', name: 'Old item', priorityPolicyId: 'p2' }
