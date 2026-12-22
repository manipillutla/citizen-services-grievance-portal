import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { CategoryAdmin, Department, PriorityPolicy, SubcategoryAdmin } from '../../api/admin'
import { bodyOf, jsonResponse, mockApi, problemResponse } from '../../test/utils'
import AdminCataloguePage from './AdminCataloguePage'

const dept = (id: string, code: string, name: string, triage = false): Department => ({
  id, code, name, description: null, contactEmail: null, triage, active: true,
})
const DEPARTMENTS = [dept('d1', 'ROADS', 'Roads and Engineering'), dept('d2', 'TRIAGE', 'Central Triage', true)]
const POLICIES: PriorityPolicy[] = [
  { id: 'p1', code: 'PRIORITY_NORMAL', name: 'Normal base priority', defaultPriority: 'NORMAL' },
  { id: 'p2', code: 'PRIORITY_HIGH', name: 'High base priority', defaultPriority: 'HIGH' },
]
const CATEGORIES: CategoryAdmin[] = [
  { id: 'c1', code: 'ROAD', name: 'Roads', description: null, sortOrder: 1, active: true, defaultDepartmentId: 'd1' },
  { id: 'c2', code: 'OLD', name: 'Old category', description: null, sortOrder: 2, active: false, defaultDepartmentId: null },
]
const POTHOLE: SubcategoryAdmin = {
  id: 's1', categoryId: 'c1', code: 'ROAD_POTHOLE', name: 'Pothole', description: null, formGuidance: null, sortOrder: 1,
  priorityPolicyId: 'p1', emergencyGuidanceRequired: false, askSafetyRisk: true, askMultipleLocations: false,
  askFacilityOutage: false, active: true,
}

function mockCatalogue(extra: Parameters<typeof mockApi>[0] = {}) {
  return mockApi({
    'GET /api/v1/admin/catalogue/categories': () => jsonResponse(CATEGORIES),
    'GET /api/v1/admin/catalogue/subcategories': () => jsonResponse([POTHOLE]),
    'GET /api/v1/admin/departments': () => jsonResponse(DEPARTMENTS),
    'GET /api/v1/admin/priority-policies': () => jsonResponse(POLICIES),
    ...extra,
  })
}

afterEach(() => vi.unstubAllGlobals())

describe('AdminCataloguePage', () => {
  it('shows categories with subcategories, default departments and inactive markers', async () => {
    mockCatalogue()
    render(<AdminCataloguePage />)

    const roads = await screen.findByRole('article', { name: /Roads/ })
    expect(within(roads).getByText(/Default department: Roads and Engineering/)).toBeInTheDocument()
    expect(within(roads).getByText(/Pothole/)).toBeInTheDocument()
    expect(within(roads).getByText(/base priority: Normal base priority/)).toBeInTheDocument()
    const old = screen.getByRole('article', { name: /Old category/ })
    expect(within(old).getByText('Inactive')).toBeInTheDocument()
    expect(within(old).getByText(/none \(Central Triage\)/)).toBeInTheDocument()
  })

  it('creates a category routed to an active department (Central Triage is not offered)', async () => {
    const fetchMock = mockCatalogue({
      'POST /api/v1/admin/catalogue/categories': () => jsonResponse({ ...CATEGORIES[0], id: 'c3' }, 201),
    })
    render(<AdminCataloguePage />)
    await screen.findByRole('article', { name: /Roads/ })

    await userEvent.click(screen.getByRole('button', { name: 'Add category' }))
    const select = screen.getByLabelText('Default department')
    expect(within(select).queryByText('Central Triage')).not.toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Code'), 'parks')
    await userEvent.type(screen.getByLabelText('Name'), 'Parks')
    await userEvent.selectOptions(select, 'd1')
    await userEvent.click(screen.getByRole('button', { name: 'Save category' }))

    expect(await screen.findByText('Category saved.')).toBeInTheDocument()
    expect(bodyOf(fetchMock, 'POST /api/v1/admin/catalogue/categories')).toEqual({
      code: 'PARKS', name: 'Parks', sortOrder: 0, defaultDepartmentId: 'd1',
    })
  })

  it('clears the default department when "None" is chosen', async () => {
    const fetchMock = mockCatalogue({
      'PATCH /api/v1/admin/catalogue/categories/c1': () => jsonResponse(CATEGORIES[0]),
    })
    render(<AdminCataloguePage />)
    await screen.findByRole('article', { name: /Roads/ })

    await userEvent.click(screen.getByRole('button', { name: 'Edit category Roads' }))
    await userEvent.selectOptions(screen.getByLabelText('Default department'), '')
    await userEvent.click(screen.getByRole('button', { name: 'Save category' }))

    await screen.findByText('Category saved.')
    expect(bodyOf(fetchMock, 'PATCH /api/v1/admin/catalogue/categories/c1')).toMatchObject({
      active: true, clearDefaultDepartment: true,
    })
  })

  it('creates a subcategory with its form questions', async () => {
    const fetchMock = mockCatalogue({
      'POST /api/v1/admin/catalogue/subcategories': () => jsonResponse({ ...POTHOLE, id: 's2' }, 201),
    })
    render(<AdminCataloguePage />)
    await screen.findByRole('article', { name: /Roads/ })

    await userEvent.click(screen.getByRole('button', { name: 'Add subcategory to Roads' }))
    await userEvent.type(screen.getByLabelText('Code'), 'road_flooded')
    await userEvent.type(screen.getByLabelText('Name'), 'Flooded road')
    await userEvent.selectOptions(screen.getByLabelText('Base priority'), 'p2')
    await userEvent.click(screen.getByLabelText('Ask: is there an immediate safety risk?'))
    await userEvent.click(screen.getByRole('button', { name: 'Save subcategory' }))

    expect(await screen.findByText('Subcategory saved.')).toBeInTheDocument()
    expect(bodyOf(fetchMock, 'POST /api/v1/admin/catalogue/subcategories')).toMatchObject({
      categoryId: 'c1', code: 'ROAD_FLOODED', name: 'Flooded road', priorityPolicyId: 'p2',
      askSafetyRisk: true, askMultipleLocations: false, emergencyGuidanceRequired: false,
    })
  })

  it('deactivates a subcategory from its edit form', async () => {
    const fetchMock = mockCatalogue({
      'PATCH /api/v1/admin/catalogue/subcategories/s1': () => jsonResponse({ ...POTHOLE, active: false }),
    })
    render(<AdminCataloguePage />)
    await screen.findByRole('article', { name: /Roads/ })

    await userEvent.click(screen.getByRole('button', { name: 'Edit subcategory Pothole' }))
    await userEvent.click(screen.getByLabelText('Active'))
    await userEvent.click(screen.getByRole('button', { name: 'Save subcategory' }))

    await screen.findByText('Subcategory saved.')
    expect(bodyOf(fetchMock, 'PATCH /api/v1/admin/catalogue/subcategories/s1')).toMatchObject({ active: false })
  })

  it('shows a server field error next to the field', async () => {
    mockCatalogue({
      'POST /api/v1/admin/catalogue/subcategories': () =>
        problemResponse(400, 'VALIDATION_ERROR', 'Invalid', {
          fieldErrors: [{ field: 'priorityPolicyId', code: 'NOT_FOUND', message: 'The chosen base priority does not exist or is inactive.' }],
        }),
    })
    render(<AdminCataloguePage />)
    await screen.findByRole('article', { name: /Roads/ })

    await userEvent.click(screen.getByRole('button', { name: 'Add subcategory to Roads' }))
    await userEvent.type(screen.getByLabelText('Code'), 'ROAD_X')
    await userEvent.type(screen.getByLabelText('Name'), 'X')
    await userEvent.click(screen.getByRole('button', { name: 'Save subcategory' }))

    expect(await screen.findByText('The chosen base priority does not exist or is inactive.')).toBeInTheDocument()
  })
})
