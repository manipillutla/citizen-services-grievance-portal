import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { bodyOf, jsonResponse, mockApi, problemResponse } from '../../test/utils'
import AdminCategoriesPage from './AdminCategoriesPage'
import { CATEGORIES, DEPARTMENTS, OLD_SUB, POTHOLE } from './catalogueTestData'

function mockCatalogue(extra: Parameters<typeof mockApi>[0] = {}) {
  return mockApi({
    'GET /api/v1/admin/catalogue/categories': () => jsonResponse(CATEGORIES),
    'GET /api/v1/admin/catalogue/subcategories': () => jsonResponse([POTHOLE, OLD_SUB]),
    'GET /api/v1/admin/departments': () => jsonResponse(DEPARTMENTS),
    ...extra,
  })
}

const renderPage = () => render(<MemoryRouter><AdminCategoriesPage /></MemoryRouter>)
const rowOf = (code: string) => within(screen.getByText(code).closest('tr') as HTMLElement)

afterEach(() => vi.unstubAllGlobals())

describe('AdminCategoriesPage (ADM-007)', () => {
  it('lists categories with subcategory counts, default departments and status', async () => {
    mockCatalogue()
    renderPage()

    await screen.findByText('ROAD')
    const roads = rowOf('ROAD')
    expect(roads.getByText('Roads')).toBeInTheDocument()
    expect(roads.getByText('1')).toBeInTheDocument()
    expect(roads.getByText('Roads and Engineering')).toBeInTheDocument()
    expect(roads.getByText('Active')).toBeInTheDocument()
    const old = rowOf('OLD')
    expect(old.getByText('Inactive')).toBeInTheDocument()
    expect(old.getByText('None (Central Triage)')).toBeInTheDocument()
  })

  it('links to the subcategories tab', async () => {
    mockCatalogue()
    renderPage()
    await screen.findByText('ROAD')
    expect(screen.getByRole('link', { name: 'Subcategories' })).toHaveAttribute('href', '/admin/catalogue/subcategories')
  })

  it('creates a category routed to an active department (Central Triage is not offered)', async () => {
    const fetchMock = mockCatalogue({
      'POST /api/v1/admin/catalogue/categories': () => jsonResponse({ ...CATEGORIES[0], id: 'c3' }, 201),
    })
    renderPage()
    await screen.findByText('ROAD')

    await userEvent.click(screen.getByRole('button', { name: /Add category/ }))
    const dialog = screen.getByRole('dialog', { name: 'Add category' })
    const select = within(dialog).getByLabelText('Default department')
    expect(within(select).queryByText('Central Triage')).not.toBeInTheDocument()
    await userEvent.type(within(dialog).getByLabelText('Code'), 'parks')
    await userEvent.type(within(dialog).getByLabelText('Name'), 'Parks')
    await userEvent.selectOptions(select, 'd1')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save category' }))

    expect(await screen.findByText('Category saved.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(bodyOf(fetchMock, 'POST /api/v1/admin/catalogue/categories')).toEqual({
      code: 'PARKS', name: 'Parks', sortOrder: 0, defaultDepartmentId: 'd1',
    })
  })

  it('checks the code format before calling the server', async () => {
    const fetchMock = mockCatalogue()
    renderPage()
    await screen.findByText('ROAD')

    await userEvent.click(screen.getByRole('button', { name: /Add category/ }))
    await userEvent.type(screen.getByLabelText('Code'), '1bad')
    await userEvent.type(screen.getByLabelText('Name'), 'Bad')
    await userEvent.click(screen.getByRole('button', { name: 'Save category' }))

    expect(screen.getByText(/Use 2 to 40 capital letters/)).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledTimes(3) // only the three initial loads
  })

  it('clears the default department when "None" is chosen', async () => {
    const fetchMock = mockCatalogue({
      'PATCH /api/v1/admin/catalogue/categories/c1': () => jsonResponse(CATEGORIES[0]),
    })
    renderPage()
    await screen.findByText('ROAD')

    await userEvent.click(screen.getByRole('button', { name: 'Edit category Roads' }))
    await userEvent.selectOptions(screen.getByLabelText('Default department'), '')
    await userEvent.click(screen.getByRole('button', { name: 'Save category' }))

    await screen.findByText('Category saved.')
    expect(bodyOf(fetchMock, 'PATCH /api/v1/admin/catalogue/categories/c1')).toMatchObject({ active: true, clearDefaultDepartment: true })
  })

  it('shows a duplicate code next to the code field', async () => {
    mockCatalogue({
      'POST /api/v1/admin/catalogue/categories': () => problemResponse(409, 'CODE_ALREADY_EXISTS', 'A category with this code already exists.'),
    })
    renderPage()
    await screen.findByText('ROAD')

    await userEvent.click(screen.getByRole('button', { name: /Add category/ }))
    await userEvent.type(screen.getByLabelText('Code'), 'ROAD')
    await userEvent.type(screen.getByLabelText('Name'), 'Duplicate')
    await userEvent.click(screen.getByRole('button', { name: 'Save category' }))

    expect(await screen.findByText('A category with this code already exists.')).toBeInTheDocument()
    expect(screen.getByLabelText('Code')).toHaveAttribute('aria-invalid', 'true')
  })
})
