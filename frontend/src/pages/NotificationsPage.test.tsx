import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, expect, it, vi } from 'vitest'
import { AuthContext } from '../auth/AuthContext'
import { fakeAuth, jsonResponse, mockApi } from '../test/utils'
import NotificationsPage from './NotificationsPage'

afterEach(() => vi.unstubAllGlobals())
it('shows inbox and marks notifications read using the existing session', async () => {
  let read = false
  const fetch = mockApi({
    'GET /api/v1/notifications?unread=false&page=0&size=20': () => jsonResponse({ page: 0, hasNext: false, unreadCount: read ? 0 : 1, items: [
      { id: 'n1', complaintId: 'c1', eventType: 'CLARIFICATION_REQUESTED', preview: 'Clarification requested — CSP-123', createdAt: '2026-12-25T05:00:00Z', readAt: read ? '2026-12-25T05:01:00Z' : null }
    ] }),
    'POST /api/v1/notifications/n1/read': () => { read = true; return new Response(null, { status: 204 }) },
  })
  render(<AuthContext.Provider value={fakeAuth({status: 'authenticated',user: { id: 'u',email: 'u@example.test',displayName: 'User',phone: null,roles: ['CITIZEN'],department: null }})}><MemoryRouter><NotificationsPage /></MemoryRouter></AuthContext.Provider>)
  expect(await screen.findByText('Clarification requested — CSP-123')).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'View complaint' })).toHaveAttribute('href','/complaints/c1')
  await userEvent.click(screen.getByRole('button', {name: 'Mark read'}))
  expect(await screen.findByRole('button', {name: 'Unread (0)'})).toBeInTheDocument()
  expect(fetch).toHaveBeenCalledWith('/api/v1/notifications/n1/read', expect.objectContaining({method: 'POST'}))
})

it('displays a centered empty state and does not show unnecessary page controls',async()=>{
 mockApi({'GET /api/v1/notifications?unread=false&page=0&size=20':()=>jsonResponse({page:0,hasNext:false,unreadCount:0,items:[]})})
 render(<AuthContext.Provider value={fakeAuth()}><MemoryRouter><NotificationsPage/></MemoryRouter></AuthContext.Provider>)
 expect(await screen.findByText('No notifications.')).toHaveClass('empty-title')
 expect(screen.getByRole('button',{name:'Mark all as read'})).toBeDisabled()
 expect(screen.queryByRole('navigation',{name:'Pagination'})).not.toBeInTheDocument()
 expect(screen.getByRole('button',{name:'Refresh'})).toBeEnabled()
})
