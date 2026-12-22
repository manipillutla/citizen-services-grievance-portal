import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { Department } from '../../api/admin'
import { bodyOf, jsonResponse, mockApi, problemResponse } from '../../test/utils'
import AdminDepartmentsPage from './AdminDepartmentsPage'

const ROADS: Department = {
  id: 'd1', code: 'ROADS', name: 'Roads and Engineering', description: null, contactEmail: null, triage: false, active: true,
}
const TRIAGE: Department = {
  id: 'd2', code: 'TRIAGE', name: 'Central Triage', description: null, contactEmail: null, triage: true, active: true,
}

afterEach(() => vi.unstubAllGlobals())

describe('AdminDepartmentsPage', () => {
  it('lists departments and marks the system department', async () => {
    mockApi({ 'GET /api/v1/admin/departments': () => jsonResponse([ROADS, TRIAGE]) })
    render(<AdminDepartmentsPage />)

    expect(await screen.findByText('Roads and Engineering')).toBeInTheDocument()
    expect(screen.getByText('System')).toBeInTheDocument()
  })

  it('checks the code format before calling the server', async () => {
    const fetchMock = mockApi({ 'GET /api/v1/admin/departments': () => jsonResponse([ROADS]) })
    render(<AdminDepartmentsPage />)
    await screen.findByText('Roads and Engineering')

    await userEvent.click(screen.getByRole('button', { name: /Add department/ }))
    await userEvent.type(screen.getByLabelText('Code'), '1bad')
    await userEvent.type(screen.getByLabelText('Name'), 'Parks')
    await userEvent.click(screen.getByRole('button', { name: 'Save department' }))

    expect(screen.getByText(/Use 2 to 40 capital letters/)).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledTimes(1) // only the initial list
  })

  it('creates a department and refreshes the list', async () => {
    let created = false
    const fetchMock = mockApi({
      'GET /api/v1/admin/departments': () => jsonResponse(created ? [ROADS, { ...ROADS, id: 'd3', code: 'PARKS', name: 'Parks' }] : [ROADS]),
      'POST /api/v1/admin/departments': () => {
        created = true
        return jsonResponse({ ...ROADS, id: 'd3', code: 'PARKS', name: 'Parks' }, 201)
      },
    })
    render(<AdminDepartmentsPage />)
    await screen.findByText('Roads and Engineering')

    await userEvent.click(screen.getByRole('button', { name: /Add department/ }))
    await userEvent.type(screen.getByLabelText('Code'), 'parks') // typed in lower case, sent in capitals
    await userEvent.type(screen.getByLabelText('Name'), '  Parks  ')
    await userEvent.click(screen.getByRole('button', { name: 'Save department' }))

    expect(await screen.findByText('Department saved.')).toBeInTheDocument()
    expect(await screen.findByText('Parks')).toBeInTheDocument()
    expect(bodyOf(fetchMock, 'POST /api/v1/admin/departments')).toEqual({ code: 'PARKS', name: 'Parks' })
  })

  it('shows a duplicate code next to the code field', async () => {
    mockApi({
      'GET /api/v1/admin/departments': () => jsonResponse([ROADS]),
      'POST /api/v1/admin/departments': () =>
        problemResponse(409, 'CODE_ALREADY_EXISTS', 'A department with this code already exists.'),
    })
    render(<AdminDepartmentsPage />)
    await screen.findByText('Roads and Engineering')

    await userEvent.click(screen.getByRole('button', { name: /Add department/ }))
    await userEvent.type(screen.getByLabelText('Code'), 'ROADS')
    await userEvent.type(screen.getByLabelText('Name'), 'Duplicate')
    await userEvent.click(screen.getByRole('button', { name: 'Save department' }))

    expect(await screen.findByText('A department with this code already exists.')).toBeInTheDocument()
    expect(screen.getByLabelText('Code')).toHaveAttribute('aria-invalid', 'true')
  })

  it('does not offer deactivation for the system department', async () => {
    mockApi({ 'GET /api/v1/admin/departments': () => jsonResponse([ROADS, TRIAGE]) })
    render(<AdminDepartmentsPage />)
    await screen.findByText('Central Triage')

    await userEvent.click(screen.getByRole('button', { name: 'Edit Central Triage' }))
    expect(screen.getByLabelText('Active')).toBeDisabled()
    expect(screen.getByLabelText('Code')).toBeDisabled()
  })

  it('shows the server explanation when a deactivation is refused', async () => {
    mockApi({
      'GET /api/v1/admin/departments': () => jsonResponse([ROADS]),
      'PATCH /api/v1/admin/departments/d1': () =>
        problemResponse(409, 'DEPARTMENT_IN_USE', 'This department is still the routing target of 7 active rule(s).'),
    })
    render(<AdminDepartmentsPage />)
    await screen.findByText('Roads and Engineering')

    await userEvent.click(screen.getByRole('button', { name: 'Edit Roads and Engineering' }))
    await userEvent.click(screen.getByLabelText('Active'))
    await userEvent.click(screen.getByRole('button', { name: 'Save department' }))

    await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent('routing target of 7 active rule(s)'))
  })
})
