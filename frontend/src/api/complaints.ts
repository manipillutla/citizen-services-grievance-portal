import { apiFetch } from './http'

export interface CreateComplaintInput {
  categoryId: string
  subcategoryId: string
  title: string
  description: string
  incidentDate?: string
  areaId?: string
  locality: string
  streetOrLandmark: string
  postalCode?: string
  safetyRisk?: boolean
  multipleLocations?: boolean
  facilityOutage?: boolean
}

export interface ComplaintCreated {
  id: string
  referenceNumber: string
  status: string
  priority: string
  submittedAt: string
  categoryName: string
  subcategoryName: string
  departmentName: string
  message: string
}

/** The Idempotency-Key makes a retry safe: the server returns the original complaint instead of a duplicate. */
export const createComplaint = (input: CreateComplaintInput, idempotencyKey: string) =>
  apiFetch<ComplaintCreated>('/api/v1/complaints', {
    method: 'POST',
    body: input,
    headers: { 'Idempotency-Key': idempotencyKey },
  })
