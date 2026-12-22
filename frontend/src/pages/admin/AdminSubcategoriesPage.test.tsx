import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { bodyOf, jsonResponse, mockApi, problemResponse } from '../../test/utils'
import AdminSubcategoriesPage from './AdminSubcategoriesPage'
import { CATEGORIES, OLD_SUB, POLICIES, POTHOLE } from './catalogueTestData'

function mockCatalogue(extra: Parameters<typeof mockApi>[0] = {}) {
  return mockApi({
    'GET /api/v1/admin/catalogue/categories': () => jsonResponse(CATEGORIES),
    'GET /api/v1/admin/catalogue/subcategories': () => jsonResponse([POTHOLE, OLD_SUB]),
    'GET /api/v1/admin/priority-policies': () => jsonResponse(POLICIES),
    ...extra,
  })
}

const renderPage = () => render(<MemoryRouter><AdminSubcategoriesPage /></MemoryRouter>)

afterEach(() => vi.unstubAllGlobals())

describe('AdminSubcategoriesPage (ADM-008)', () => {
  it('lists subcategories with their category, base priority and status', async () => {
    mockCatalogue()
    renderPage()

    const row = within((await screen.findByText('ROAD_POTHOLE')).closest('tr') as HTMLElement)
    expect(row.getByText('Pothole')).toBeInTheDocument()
    expect(row.getByText('Roads')).toBeInTheDocument()
    expect(row.getByText('Normal base priority')).toBeInTheDocument()
    expect(within(screen.getByText('OLD_ITEM').closest('tr') as HTMLElement).getByText('High base priority')).toBeInTheDocument()
  })

  it('filters by category', async () => {
    mockCatalogue()
    renderPage()
    await screen.findByText('ROAD_POTHOLE')

    await userEvent.selectOptions(screen.getByLabelText('Filter by category'), 'c2')
    expect(screen.queryByText('ROAD_POTHOLE')).not.toBeInTheDocument()
    expect(screen.getByText('OLD_ITEM')).toBeInTheDocument()

    await userEvent.selectOptions(screen.getByLabelText('Filter by category'), 'c1')
    await userEvent.click(screen.getByRole('button', { name: /Add subcategory/ }))
    expect(screen.getByLabelText('Category')).toHaveValue('c1') // the filter pre-selects the category
  })

  it('creates a subcategory with its form questions', async () => {
    const fetchMock = mockCatalogue({
      'POST /api/v1/admin/catalogue/subcategories': () => jsonResponse({ ...POTHOLE, id: 's3' }, 201),
    })
    renderPage()
    await screen.findByText('ROAD_POTHOLE')

    await userEvent.click(screen.getByRole('button', { name: /Add subcategory/ }))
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
    renderPage()
    await screen.findByText('ROAD_POTHOLE')

    await userEvent.click(screen.getByRole('button', { name: 'Edit subcategory Pothole' }))
    expect(screen.getByLabelText('Category')).toBeDisabled()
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
    renderPage()
    await screen.findByText('ROAD_POTHOLE')

    await userEvent.click(screen.getByRole('button', { name: /Add subcategory/ }))
    await userEvent.type(screen.getByLabelText('Code'), 'ROAD_X')
    await userEvent.type(screen.getByLabelText('Name'), 'X')
    await userEvent.click(screen.getByRole('button', { name: 'Save subcategory' }))

    expect(await screen.findByText('The chosen base priority does not exist or is inactive.')).toBeInTheDocument()
  })
})
