import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../auth/AuthContext'
import { bodyOf, fakeAuth, jsonResponse, mockApi, problemResponse } from '../../test/utils'
import type { ComplaintView, QueueItem } from '../../api/workflow'
import ComplaintQueuePage from './ComplaintQueuePage'
import ComplaintDetailPage from './ComplaintDetailPage'

const item: QueueItem = { id: 'c1', referenceNumber: 'CSP-2026-ABC23456', title: 'Pothole near park', status: 'UNDER_REVIEW', priority: 'HIGH', categoryId: 'cat', categoryName: 'Roads', departmentName: 'Roads department', submittedAt: '2026-12-25T05:00:00Z', updatedAt: '2026-12-25T05:00:00Z', version: 0 }
const detail = { complaint: item, description: 'A pothole at the park entrance.', serviceLocation: 'Test ward', subcategoryName: 'Pothole' }
const history = [{ toStatus: 'SUBMITTED', createdAt: item.submittedAt }, { fromStatus: 'SUBMITTED', toStatus: 'UNDER_REVIEW', createdAt: item.submittedAt }]
const auth = (view: ComplaintView) => fakeAuth({ status: 'authenticated', user: { id: 'u', email: 'user@example.test', displayName: 'Test User', phone: null, roles: [view], department: view === 'CITIZEN' ? null : { id: 'd', name: 'Roads department', code: 'ROADS' } } })
function showQueue(view: ComplaintView) {
  render(<AuthContext.Provider value={auth(view)}><MemoryRouter><ComplaintQueuePage view={view} /></MemoryRouter></AuthContext.Provider>)
}
function showDetail(view: ComplaintView) {
  render(<AuthContext.Provider value={auth(view)}><MemoryRouter initialEntries={['/case/c1']}><Routes><Route path="/case/:id" element={<ComplaintDetailPage view={view} />} /></Routes></MemoryRouter></AuthContext.Provider>)
}
afterEach(() => vi.unstubAllGlobals())
describe('complaint workflow', () => {
  it('loads the officer queue and submits filters to the server', async () => {
    const fetch = mockApi({
      'GET /api/v1/catalogue/categories': () => jsonResponse([]),
      'GET /api/v1/work-queue/mine?page=0&size=20': () => jsonResponse({ items: [item], page: 0, size: 20, hasNext: false }),
      'GET /api/v1/work-queue/mine?page=0&size=20&q=park&status=ASSIGNED': () => jsonResponse({ items: [], page: 0, size: 20, hasNext: false }),
    })
    showQueue('OFFICER')
    expect(await screen.findByText(item.title)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Open ' + item.referenceNumber })).toHaveAttribute('href', '/officer/complaints/c1')
    await userEvent.type(screen.getByLabelText('Search reference or title'), 'park')
    await userEvent.selectOptions(screen.getByLabelText('Status'), 'ASSIGNED')
    await userEvent.click(screen.getByRole('button', { name: 'Apply filters' }))
    expect(await screen.findByText('No complaints found')).toBeInTheDocument()
    expect(fetch).toHaveBeenCalledTimes(3)
  })
  it('shows citizen tracking with a public timeline and no assignment controls', async () => {
    mockApi({
      'GET /api/v1/complaints/c1?view=CITIZEN': () => jsonResponse(detail),
      'GET /api/v1/complaints/c1/history?view=CITIZEN': () => jsonResponse(history),
    })
    showDetail('CITIZEN')
    expect(await screen.findByRole('heading', { name: item.title })).toBeInTheDocument()
    expect(screen.getByText('Submitted', { selector: 'b' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Assign complaint' })).not.toBeInTheDocument()
  })
  it('manager selects an eligible officer and sends the complaint version', async () => {
    let saved = false
    const fetch = mockApi({
      'GET /api/v1/complaints/c1?view=MANAGER': () => jsonResponse(saved ? { ...detail, complaint: { ...item, status: 'ASSIGNED', assigneeId: 'o1', version: 1 } } : detail),
      'GET /api/v1/complaints/c1/history?view=MANAGER': () => jsonResponse(history),
      'GET /api/v1/departments/d/officers?view=MANAGER': () => jsonResponse([{ id: 'o1', email: 'officer@example.test' }]),
      'POST /api/v1/complaints/c1/assignments?view=MANAGER': () => { saved = true; return jsonResponse(detail) },
    })
    showDetail('MANAGER')
    await userEvent.click(await screen.findByRole('button', { name: 'Assign complaint' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.selectOptions(await within(dialog).findByLabelText('Officer'), 'o1')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save assignment' }))
    expect(await screen.findByText('Assignment saved.')).toBeInTheDocument()
    expect(bodyOf(fetch, 'POST /api/v1/complaints/c1/assignments?view=MANAGER')).toEqual({ officerId: 'o1', reason: '', version: 0 })
    expect(await screen.findByRole('button', { name: 'Reassign complaint' })).toBeInTheDocument()
  })
  it('a conflicting officer update requires a refresh', async () => {
    const assigned = { ...detail, complaint: { ...item, status: 'ASSIGNED', version: 1 } }
    mockApi({
      'GET /api/v1/complaints/c1?view=OFFICER': () => jsonResponse(assigned),
      'GET /api/v1/complaints/c1/history?view=OFFICER': () => jsonResponse(history),
      'POST /api/v1/complaints/c1/transitions?view=OFFICER': () => problemResponse(409, 'VERSION_CONFLICT', 'The complaint changed.'),
    })
    showDetail('OFFICER')
    await userEvent.click(await screen.findByRole('button', { name: 'Start work' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Start work' }))
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('The complaint changed.')
    expect(within(dialog).getByRole('button', { name: 'Start work' })).toBeDisabled()
    expect(within(dialog).getByRole('button', { name: 'Refresh complaint' })).toBeEnabled()
  })
  it('manager requests clarification with version and public question', async () => {
    const fetch = mockApi({
      'GET /api/v1/complaints/c1?view=MANAGER': () => jsonResponse(detail),
      'GET /api/v1/complaints/c1/history?view=MANAGER': () => jsonResponse(history),
      'POST /api/v1/complaints/c1/clarification?view=MANAGER': () => jsonResponse(detail),
    })
    showDetail('MANAGER')
    await userEvent.click(await screen.findByRole('button', { name: 'Request clarification' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.type(within(dialog).getByLabelText('Question for citizen'), 'Where is the pothole?')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Request clarification' }))
    expect(await screen.findByText('Request clarification saved.')).toBeInTheDocument()
    expect(bodyOf(fetch, 'POST /api/v1/complaints/c1/clarification?view=MANAGER')).toEqual({ version: 0, body: 'Where is the pothole?' })
  })
  it('citizen can see the public conversation and reply but cannot see internal notes', async () => {
    const waiting = { ...detail, complaint: { ...item, status: 'WAITING_FOR_CITIZEN', version: 1 } }
    const fetch = mockApi({
      'GET /api/v1/complaints/c1?view=CITIZEN': () => jsonResponse(waiting),
      'GET /api/v1/complaints/c1/history?view=CITIZEN': () => jsonResponse(history),
      'GET /api/v1/complaints/c1/messages?view=CITIZEN&page=0': () => jsonResponse({ messages: { items: [], hasNext: false }, clarification: { question: 'Which road?', dueDate: '2026-12-30' } }),
      'POST /api/v1/complaints/c1/clarification/reply?view=CITIZEN': () => jsonResponse(detail),
    })
    showDetail('CITIZEN')
    await userEvent.click(await screen.findByRole('button', { name: 'Citizen conversation' }))
    expect(await screen.findByText('Which road?')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Internal notes' })).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Reply to clarification' }))
    await userEvent.type(screen.getByLabelText('Clarification response'), 'Main street')
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Reply to clarification' }))
    expect(await screen.findByText('Reply to clarification saved.')).toBeInTheDocument()
    expect(bodyOf(fetch, 'POST /api/v1/complaints/c1/clarification/reply?view=CITIZEN')).toEqual({ version: 1, body: 'Main street' })
  })
  it('submits rating and comment for the current resolution', async () => {
    let sent = false
    const resolved = { ...detail, complaint: { ...item, status: 'RESOLVED', version: 3 }, resolvedAt: new Date().toISOString() }
    const fetch = mockApi({
      'GET /api/v1/complaints/c1?view=CITIZEN': () => jsonResponse(resolved),
      'GET /api/v1/complaints/c1/history?view=CITIZEN': () => jsonResponse(history),
      'GET /api/v1/complaints/c1/feedback': () => jsonResponse(sent ? { cycle: 1, canSubmit: false, feedback: { cycle: 1, rating: 5, comment: 'Good repair', submittedAt: item.submittedAt } } : { cycle: 1, canSubmit: true }),
      'POST /api/v1/complaints/c1/feedback': () => { sent = true; return jsonResponse({ cycle: 1, canSubmit: false }) },
    })
    showDetail('CITIZEN')
    await userEvent.click(await screen.findByRole('button', { name: 'Feedback' }))
    await userEvent.selectOptions(await screen.findByLabelText('Rating'), '5')
    await userEvent.type(screen.getByLabelText('Comment (optional)'), 'Good repair')
    await userEvent.click(screen.getByRole('button', { name: 'Submit feedback' }))
    expect(await screen.findByText(/Feedback submitted for cycle 1: 5\/5/)).toBeInTheDocument()
    expect(bodyOf(fetch, 'POST /api/v1/complaints/c1/feedback')).toEqual({ version: 3, rating: 5, comment: 'Good repair' })
  })
  it('does not offer reopening when the citizen limit is exhausted', async () => {
    mockApi({
      'GET /api/v1/complaints/c1?view=CITIZEN': () => jsonResponse({ ...detail, complaint: { ...item, status: 'CLOSED' }, resolvedAt: new Date().toISOString(), citizenReopenCount: 2 }),
      'GET /api/v1/complaints/c1/history?view=CITIZEN': () => jsonResponse(history),
    })
    showDetail('CITIZEN')
    expect(await screen.findByText(/Reopening is no longer available/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Reopen complaint' })).not.toBeInTheDocument()
  })

})
