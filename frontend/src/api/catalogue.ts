import { apiFetch } from './http'

export interface CatalogueSubcategory {
  id: string
  code: string
  name: string
  description: string | null
  formGuidance: string | null
  emergencyGuidanceRequired: boolean
  askSafetyRisk: boolean
  askMultipleLocations: boolean
  askFacilityOutage: boolean
}

export interface CatalogueCategory {
  id: string
  code: string
  name: string
  description: string | null
  subcategories: CatalogueSubcategory[]
}

export interface Area {
  id: string
  code: string
  name: string
}

export const fetchCatalogue = () => apiFetch<CatalogueCategory[]>('/api/v1/catalogue/categories')
export const fetchAreas = () => apiFetch<Area[]>('/api/v1/catalogue/areas')

/** Same data as fetchCatalogue, readable without signing in (used by the public website). */
export const fetchPublicCatalogue = () => apiFetch<CatalogueCategory[]>('/api/v1/public/catalogue/categories', { auth: false })
