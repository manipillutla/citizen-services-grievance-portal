import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { Area, CatalogueCategory } from '../../api/catalogue'
import type { ComplaintCreated } from '../../api/complaints'
import { bodyOf, jsonResponse, mockApi, problemResponse } from '../../test/utils'
import NewComplaintPage from './NewComplaintPage'

const sub = (id: string, code: string, name: string, extra: object = {}) => ({
  id, code, name, description: null, formGuidance: null, emergencyGuidanceRequired: false,
  askSafetyRisk: false, askMultipleLocations: false, askFacilityOutage: false, ...extra,
})
const CATEGORIES: CatalogueCategory[] = [
  { id: 'c-light', code: 'LIGHT', name: 'Public street lighting', description: null, subcategories: [
    sub('s-out', 'LIGHT_NOT_WORKING', 'Streetlight not working', { formGuidance: 'Tell us which pole, if you know.' }),
    sub('s-wire', 'LIGHT_EXPOSED_WIRING', 'Exposed wiring', { emergencyGuidanceRequired: true, askSafetyRisk: true }),
  ] },
  { id: 'c-road', code: 'ROAD', name: 'Roads and transportation', description: null, subcategories: [
    sub('s-pothole', 'ROAD_POTHOLE', 'Pothole', { askSafetyRisk: true, askMultipleLocations: true }),
  ] },
]
const AREAS: Area[] = [{ id: 'a12', code: 'WARD_12', name: 'Demo Ward 12' }]
const CREATED: ComplaintCreated = {
  id: 'cmp-1', referenceNumber: 'CSP-2026-7K4M9Q2X', status: 'UNDER_REVIEW', priority: 'NORMAL', submittedAt: '2026-12-20T09:15:00Z',
  categoryName: 'Public street lighting', subcategoryName: 'Streetlight not working', departmentName: 'Electrical / Street Lighting',
  message: 'Complaint submitted successfully.',
}

function mockWizard(post: (url: string, init: RequestInit) => Response | Promise<Response> = () => jsonResponse(CREATED, 201)) {
  return mockApi({
    'GET /api/v1/catalogue/categories': () => jsonResponse(CATEGORIES),
    'GET /api/v1/catalogue/areas': () => jsonResponse(AREAS),
    'POST /api/v1/complaints': post,
  })
}
const renderWizard = () => render(<MemoryRouter><NewComplaintPage /></MemoryRouter>)
const click = (name: string | RegExp) => userEvent.click(screen.getByRole('button', { name }))

async function chooseCategory(name: RegExp = /Public street lighting/) {
  await userEvent.click(await screen.findByRole('radio', { name }))
  await click('Continue')
}
async function fillDetails(subcategory = 's-out') {
  await userEvent.selectOptions(screen.getByLabelText('Subcategory *'), subcategory)
  await userEvent.type(screen.getByLabelText('Complaint title *'), 'Streetlight not working near the park')
  await userEvent.type(screen.getByLabelText('Description *'), 'The light at the park entrance has been out for three days.')
}
async function fillLocation() {
  await userEvent.selectOptions(screen.getByLabelText('Ward'), 'a12')
  await userEvent.type(screen.getByLabelText('Area / locality *'), 'Community Park')
  await userEvent.type(screen.getByLabelText('Street or landmark *'), 'Park entrance')
}
async function goToReview() {
  await chooseCategory()
  await fillDetails()
  await click('Continue')
  await fillLocation()
  await click('Continue')
  await click('Continue')
}

afterEach(() => vi.unstubAllGlobals())

describe('NewComplaintPage', () => {
  it('shows the categories and asks for one before continuing', async () => {
    mockWizard()
    renderWizard()
    expect(await screen.findByRole('radio', { name: /Public street lighting/ })).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: /Roads and transportation/ })).toHaveTextContent('Pothole')
    await click('Continue')
    expect(screen.getByText('Please choose a category.')).toBeInTheDocument()
    expect(screen.getByRole('list', { name: 'Progress' })).toBeInTheDocument()
  })

  it('shows the extra questions and emergency guidance only where the subcategory needs them', async () => {
    mockWizard()
    renderWizard()
    await chooseCategory(/Roads and transportation/)

    await userEvent.selectOptions(screen.getByLabelText('Subcategory *'), 's-pothole')
    expect(screen.getByLabelText('Is anyone at immediate risk?')).toBeInTheDocument()
    expect(screen.getByLabelText('Are several locations or many people affected?')).toBeInTheDocument()
    expect(screen.queryByLabelText('Is an essential public facility out of service?')).not.toBeInTheDocument()
    expect(screen.getByText(/This portal is not an emergency service/)).toBeInTheDocument()
  })

  it('warns about danger for subcategories that need emergency guidance, and shows form guidance', async () => {
    mockWizard()
    renderWizard()
    await chooseCategory()
    await userEvent.selectOptions(screen.getByLabelText('Subcategory *'), 's-out')
    expect(screen.getByText('Tell us which pole, if you know.')).toBeInTheDocument()
    expect(screen.queryByText(/This kind of problem can be dangerous/)).not.toBeInTheDocument()
    await userEvent.selectOptions(screen.getByLabelText('Subcategory *'), 's-wire')
    expect(screen.getByText(/This kind of problem can be dangerous/)).toBeInTheDocument()
  })

  it('validates the details and the location before moving on', async () => {
    mockWizard()
    renderWizard()
    await chooseCategory()

    await userEvent.type(screen.getByLabelText('Complaint title *'), 'abc')
    await userEvent.type(screen.getByLabelText('Description *'), 'too short')
    fireEvent.change(screen.getByLabelText('Incident date (optional)'), { target: { value: '2999-01-01' } })
    await click('Continue')
    expect(screen.getByText('Please choose a subcategory.')).toBeInTheDocument()
    expect(screen.getByText('Please enter a title of 5 to 100 characters.')).toBeInTheDocument()
    expect(screen.getByText('Please describe the problem in 20 to 1000 characters.')).toBeInTheDocument()
    expect(screen.getByText('The incident date cannot be in the future.')).toBeInTheDocument()

    await userEvent.clear(screen.getByLabelText('Complaint title *'))
    await userEvent.clear(screen.getByLabelText('Description *'))
    fireEvent.change(screen.getByLabelText('Incident date (optional)'), { target: { value: '' } })
    await fillDetails()
    await click('Continue')
    await click('Continue')
    expect(screen.getByText('Please enter the area or locality.')).toBeInTheDocument()
    expect(screen.getByText('Please enter a street or landmark.')).toBeInTheDocument()
  })

  it('needs the confirmation on the review step', async () => {
    const fetchMock = mockWizard()
    renderWizard()
    await goToReview()
    await click('Submit complaint')
    expect(screen.getByText('Please confirm the details are accurate.')).toBeInTheDocument()
    expect(fetchMock.mock.calls.some(([, init]) => init?.method === 'POST')).toBe(false)
  })

  it('submits with an Idempotency-Key and shows the reference number', async () => {
    const fetchMock = mockWizard()
    renderWizard()
    await chooseCategory(/Roads and transportation/)
    await userEvent.selectOptions(screen.getByLabelText('Subcategory *'), 's-pothole')
    await userEvent.type(screen.getByLabelText('Complaint title *'), 'Deep pothole on Park Road')
    await userEvent.type(screen.getByLabelText('Description *'), 'A deep pothole near the bus stop is dangerous for bikes.')
    await userEvent.selectOptions(screen.getByLabelText('Is anyone at immediate risk?'), 'yes')
    await click('Continue')
    await fillLocation()
    await click('Continue')
    await click('Continue')
    await userEvent.click(screen.getByLabelText(/I confirm the details are accurate/))
    await click('Submit complaint')

    expect(await screen.findByRole('heading', { name: 'Complaint submitted' })).toBeInTheDocument()
    expect(screen.getByTestId('reference')).toHaveTextContent('CSP-2026-7K4M9Q2X')
    expect(screen.getByText('Under review')).toBeInTheDocument()
    expect(screen.getByText('Electrical / Street Lighting')).toBeInTheDocument()

    const call = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')!
    expect((call[1]!.headers as Record<string, string>)['Idempotency-Key']).toMatch(/.{8,}/)
    expect(bodyOf(fetchMock, 'POST /api/v1/complaints')).toEqual({
      categoryId: 'c-road', subcategoryId: 's-pothole', title: 'Deep pothole on Park Road',
      description: 'A deep pothole near the bus stop is dangerous for bikes.', areaId: 'a12', locality: 'Community Park',
      streetOrLandmark: 'Park entrance', safetyRisk: true,
    })
  })

  it('goes back to the right step and shows the message when the server rejects a field', async () => {
    mockWizard(() => problemResponse(400, 'VALIDATION_ERROR', 'Invalid', {
      fieldErrors: [{ field: 'title', code: 'INVALID_LENGTH', message: 'Please enter a title of 5 to 100 characters.' }],
    }))
    renderWizard()
    await goToReview()
    await userEvent.click(screen.getByLabelText(/I confirm the details are accurate/))
    await click('Submit complaint')

    expect(await screen.findByText('Some details need attention before the complaint can be submitted.')).toBeInTheDocument()
    expect(screen.getByLabelText('Complaint title *')).toHaveAttribute('aria-invalid', 'true')
    expect(screen.getByText('Step 2 of 5 · Fields marked * are required.')).toBeInTheDocument()
  })

  it('reuses the same Idempotency-Key when the user retries after a failure', async () => {
    let calls = 0
    const fetchMock = mockWizard(() => {
      calls += 1
      if (calls === 1) throw new TypeError('Failed to fetch')
      return jsonResponse(CREATED, 201)
    })
    renderWizard()
    await goToReview()
    await userEvent.click(screen.getByLabelText(/I confirm the details are accurate/))
    await click('Submit complaint')
    expect(await screen.findByText(/Cannot reach the server/)).toBeInTheDocument()

    await click('Submit complaint')
    expect(await screen.findByRole('heading', { name: 'Complaint submitted' })).toBeInTheDocument()
    const keys = fetchMock.mock.calls.filter(([, init]) => init?.method === 'POST')
      .map(([, init]) => (init!.headers as Record<string, string>)['Idempotency-Key'])
    expect(keys).toHaveLength(2)
    expect(keys[0]).toBe(keys[1])
  })

  it('sends only one request when the submit button is pressed twice quickly', async () => {
    let release: (r: Response) => void = () => {}
    const fetchMock = mockWizard(() => new Promise<Response>((resolve) => { release = resolve }))
    renderWizard()
    await goToReview()
    await userEvent.click(screen.getByLabelText(/I confirm the details are accurate/))
    await userEvent.dblClick(screen.getByRole('button', { name: 'Submit complaint' }))

    expect(fetchMock.mock.calls.filter(([, init]) => init?.method === 'POST')).toHaveLength(1)
    expect(screen.getByRole('button', { name: 'Submitting…' })).toBeDisabled()
    release(jsonResponse(CREATED, 201))
    expect(await screen.findByRole('heading', { name: 'Complaint submitted' })).toBeInTheDocument()
  })

  it('lets the user edit a section from the review step and start another complaint afterwards', async () => {
    mockWizard()
    renderWizard()
    await goToReview()
    await userEvent.click(screen.getByRole('button', { name: 'Edit location' }))
    expect(screen.getByLabelText('Area / locality *')).toHaveValue('Community Park')

    await click('Continue')
    await click('Continue')
    await userEvent.click(screen.getByLabelText(/I confirm the details are accurate/))
    await click('Submit complaint')
    await screen.findByRole('heading', { name: 'Complaint submitted' })
    await click('Submit another complaint')
    expect(await screen.findByRole('radio', { name: /Public street lighting/ })).toHaveAttribute('aria-checked', 'false')
  })

  it('offers a retry when the form data cannot be loaded', async () => {
    let attempt = 0
    mockApi({
      'GET /api/v1/catalogue/categories': () => (++attempt === 1 ? problemResponse(500, 'INTERNAL_ERROR', 'Something went wrong.') : jsonResponse(CATEGORIES)),
      'GET /api/v1/catalogue/areas': () => jsonResponse(AREAS),
    })
    renderWizard()
    expect(await screen.findByRole('alert')).toHaveTextContent('Something went wrong.')
    await click('Try again')
    await waitFor(() => expect(screen.getByRole('radio', { name: /Public street lighting/ })).toBeInTheDocument())
    expect(within(screen.getByRole('list', { name: 'Progress' })).getAllByRole('listitem')).toHaveLength(5)
  })
  it('uploads selected evidence only after acceptance and retries a failed file without resubmitting', async () => {
    let uploads=0
    const fetchMock=mockApi({
      'GET /api/v1/catalogue/categories':()=>jsonResponse(CATEGORIES),
      'GET /api/v1/catalogue/areas':()=>jsonResponse(AREAS),
      'POST /api/v1/complaints':()=>jsonResponse(CREATED,201),
      'POST /api/v1/complaints/cmp-1/attachments?view=CITIZEN':()=>++uploads===1?problemResponse(400,'UPLOAD_ERROR','Try this file again.'):jsonResponse({id:'file1'},201),
    })
    renderWizard()
    await chooseCategory();await fillDetails();await click('Continue');await fillLocation();await click('Continue')
    await userEvent.upload(screen.getByLabelText(/Choose evidence/),new File(['%PDF-1.4'],'evidence.pdf',{type:'application/pdf'}))
    expect(uploads).toBe(0);await click('Continue')
    await userEvent.click(screen.getByLabelText(/I confirm the details are accurate/));await click('Submit complaint')
    expect(await screen.findByRole('heading',{name:'Complaint submitted'})).toBeInTheDocument()
    expect(await screen.findByText(/Your complaint is saved. Retry/)).toBeInTheDocument()
    await click('Retry failed evidence')
    await screen.findByText('evidence.pdf · Uploaded')
    const postCalls=fetchMock.mock.calls.filter(([,init])=>init?.method==='POST')
    expect(postCalls.map(([url])=>url)).toEqual(['/api/v1/complaints','/api/v1/complaints/cmp-1/attachments?view=CITIZEN','/api/v1/complaints/cmp-1/attachments?view=CITIZEN'])
    expect((postCalls[1][1]?.headers as Record<string,string>)['Idempotency-Key']).toBe((postCalls[2][1]?.headers as Record<string,string>)['Idempotency-Key'])
  })

})
