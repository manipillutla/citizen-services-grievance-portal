import { MemoryRouter } from 'react-router-dom'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, expect, it, vi } from 'vitest'
import { bodyOf, jsonResponse, mockApi } from '../../test/utils'
import AdminStaffPage from './AdminStaffPage'

afterEach(() => vi.unstubAllGlobals())

it('creates a department-scoped staff member without offering an admin role or displaying the password', async () => {
  const password = 'Synthetic-Staff-Test-2026'
  const department = { id: 'd1', code: 'ROADS', name: 'Roads', description: null, contactEmail: null, triage: false, active: true }
  const staff = { id: 's1', email: 'new.officer@example.test', departmentId: 'd1', departmentName: 'Roads', role: 'OFFICER', accountStatus: 'ACTIVE' }
  let created = false
  const api = mockApi({
    'GET /api/v1/admin/staff?page=0&size=20': () => jsonResponse({ items: created ? [staff] : [], page: 0, size: 20, hasNext: false }),
    'GET /api/v1/admin/departments': () => jsonResponse([department, { ...department, id: 'd2', name: 'Inactive', active: false }]),
    'POST /api/v1/admin/staff': () => { created = true; return jsonResponse(staff, 201) },
  })
  render(<MemoryRouter><AdminStaffPage /></MemoryRouter>)
  await screen.findByText('No staff accounts found.')
  await userEvent.click(screen.getByRole('button', { name: /Create staff account/ }))
  await screen.findByLabelText('Work email')
  expect(within(screen.getByLabelText('Role')).getAllByRole('option').map(o => o.textContent)).toEqual(['Officer', 'Department Manager'])
  expect(within(screen.getByLabelText('Department')).queryByRole('option', { name: 'Inactive' })).not.toBeInTheDocument()
  await userEvent.type(screen.getByLabelText('Work email'), staff.email)
  await userEvent.selectOptions(screen.getByLabelText('Department'), 'd1')
  await userEvent.type(screen.getByLabelText('Initial password'), password)
  await userEvent.click(screen.getByRole('button', { name: 'Create account' }))
  expect(await screen.findByText(staff.email)).toBeInTheDocument()
  expect(screen.getByText('Staff account created.')).toBeInTheDocument()
  expect(screen.queryByText(password)).not.toBeInTheDocument()
  expect(bodyOf(api, 'POST /api/v1/admin/staff')).toEqual({ email: staff.email, password, role: 'OFFICER', departmentId: 'd1' })
})
