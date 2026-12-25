import type { CreateComplaintInput } from '../../api/complaints'

export type Answer = '' | 'yes' | 'no' | 'unknown'

export interface WizardValues {
  categoryId: string
  subcategoryId: string
  title: string
  description: string
  incidentDate: string
  safetyRisk: Answer
  multipleLocations: Answer
  facilityOutage: Answer
  areaId: string
  locality: string
  streetOrLandmark: string
  postalCode: string
  confirmed: boolean
}

export const EMPTY_VALUES: WizardValues = {
  categoryId: '', subcategoryId: '', title: '', description: '', incidentDate: '', safetyRisk: '', multipleLocations: '',
  facilityOutage: '', areaId: '', locality: '', streetOrLandmark: '', postalCode: '', confirmed: false,
}

export const STEP_LABELS = ['Category', 'Details', 'Location', 'Attachments', 'Review']
export type Errors = Partial<Record<string, string>>

/** Which wizard step shows each server field, so a server error can send the user back to the right place. */
export const FIELD_STEP: Record<string, number> = {
  categoryId: 0, subcategoryId: 1, title: 1, description: 1, incidentDate: 1,
  areaId: 2, locality: 2, streetOrLandmark: 2, postalCode: 2,
}

const POSTAL = /^[A-Za-z0-9 -]{3,10}$/

export function todayIso(): string {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function validateStep(step: number, v: WizardValues): Errors {
  const e: Errors = {}
  if (step === 0 && !v.categoryId) e.categoryId = 'Please choose a category.'
  if (step === 1) {
    if (!v.subcategoryId) e.subcategoryId = 'Please choose a subcategory.'
    const title = v.title.trim()
    if (title.length < 5 || title.length > 100) e.title = 'Please enter a title of 5 to 100 characters.'
    const description = v.description.trim()
    if (description.length < 20 || description.length > 1000) e.description = 'Please describe the problem in 20 to 1000 characters.'
    if (v.incidentDate && v.incidentDate > todayIso()) e.incidentDate = 'The incident date cannot be in the future.'
  }
  if (step === 2) {
    if (!v.locality.trim()) e.locality = 'Please enter the area or locality.'
    if (!v.streetOrLandmark.trim()) e.streetOrLandmark = 'Please enter a street or landmark.'
    if (v.postalCode.trim() && !POSTAL.test(v.postalCode.trim())) e.postalCode = 'Please enter a valid postal code, or leave it empty.'
  }
  if (step === 4 && !v.confirmed) e.confirmed = 'Please confirm the details are accurate.'
  return e
}

function answer(value: Answer): boolean | undefined {
  return value === 'yes' ? true : value === 'no' ? false : undefined
}

export function toRequest(v: WizardValues): CreateComplaintInput {
  return {
    categoryId: v.categoryId,
    subcategoryId: v.subcategoryId,
    title: v.title.trim(),
    description: v.description.trim(),
    incidentDate: v.incidentDate || undefined,
    areaId: v.areaId || undefined,
    locality: v.locality.trim(),
    streetOrLandmark: v.streetOrLandmark.trim(),
    postalCode: v.postalCode.trim() || undefined,
    safetyRisk: answer(v.safetyRisk),
    multipleLocations: answer(v.multipleLocations),
    facilityOutage: answer(v.facilityOutage),
  }
}

export function newIdempotencyKey(): string {
  const c = globalThis.crypto
  if (c && typeof c.randomUUID === 'function') return c.randomUUID()
  return 'k' + Math.random().toString(36).slice(2) + Date.now().toString(36)
}

export const STATUS_LABEL: Record<string, string> = {
  SUBMITTED: 'Submitted', UNDER_REVIEW: 'Under review', ASSIGNED: 'Assigned', IN_PROGRESS: 'In progress',
  WAITING_FOR_CITIZEN: 'Waiting for citizen', RESOLVED: 'Resolved', CLOSED: 'Closed', REJECTED: 'Rejected', REOPENED: 'Reopened',
}
