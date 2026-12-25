import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import type { AuthUser } from '../api/auth'
import { AuthContext } from '../auth/AuthContext'
import { fakeAuth, mockApi, jsonResponse } from '../test/utils'
import AppShell from './AppShell'

function user(roles: string[]): AuthUser {
  return { id: 'u1', email: 'test@demo.example', displayName: 'Test User', phone: null, roles, department: null }
}
function renderShell(roles: string[], logout = vi.fn().mockResolvedValue(undefined), path = '/') {
  mockApi({'GET /api/v1/notifications/unread-count':()=>jsonResponse({unreadCount:0})})
  render(<AuthContext.Provider value={fakeAuth({ status: 'authenticated', user: user(roles), logout })}>
    <MemoryRouter initialEntries={[path]}><Routes><Route element={<AppShell/>}><Route path="*" element={<p>page content</p>}/></Route>
      <Route path="/signed-out" element={<p>signed out page</p>}/></Routes></MemoryRouter>
  </AuthContext.Provider>)
  return logout
}
const sidebar=()=>within(screen.getByRole('complementary',{name:'Main navigation'}))
describe('V2.1 AppShell', () => {
  it('collapses Administration and Operations independently, with dashboard and account outside both', async () => {
    renderShell(['SUPER_ADMIN'])
    const side=sidebar(), admin=side.getByRole('button',{name:'Administration'}), ops=side.getByRole('button',{name:'Operations'})
    expect(admin).toHaveAttribute('aria-expanded','false')
    expect(ops).toHaveAttribute('aria-expanded','false')
    expect(side.queryByRole('link',{name:'Departments'})).not.toBeInTheDocument()
    await userEvent.click(admin)
    expect(side.getByRole('link',{name:'Departments'})).toHaveAttribute('href','/admin/departments')
    expect(side.getByRole('link',{name:'Notification settings'})).toHaveAttribute('href','/admin/notification-settings')
    await userEvent.click(ops)
    expect(side.getByRole('link',{name:'Complaints'})).toHaveAttribute('href','/admin/complaints')
    expect(admin).toHaveAttribute('aria-expanded','true')
    await userEvent.click(admin)
    expect(side.queryByRole('link',{name:'Departments'})).not.toBeInTheDocument()
    expect(side.getByRole('link',{name:'Audit logs'})).toBeVisible()
    expect(side.getByRole('link',{name:'Dashboard'})).toHaveAttribute('aria-current','page')
    expect(side.getByRole('link',{name:'Account settings'})).toBeVisible()
    expect(side.getByRole('button',{name:'Sign out'})).toBeVisible()
  })
  it.each([
    ['CITIZEN',['Dashboard','New complaint','My complaints','Notifications','Service directory','Help & support','Account settings']],
    ['OFFICER',['Dashboard','Assigned complaints','SLA watch','Work history','Notifications','Account settings']],
    ['MANAGER',['Dashboard','Complaint register','Team workload','SLA monitoring','Escalations','Reports','Notifications','Account settings']],
  ])('shows the exact simple %s menu', (role,labels)=>{
    renderShell([role as string])
    expect(sidebar().getAllByRole('link').map(l=>l.textContent?.replace(/^[^A-Za-z]+/,''))).toEqual(labels)
    expect(sidebar().queryByRole('button',{name:'Administration'})).not.toBeInTheDocument()
    expect(screen.queryByText(/Demo portal · Not an official government site/i)).not.toBeInTheDocument()
  })
  it('uses the highest role for multiple granted roles',()=>{renderShell(['CITIZEN','OFFICER']);expect(screen.getByText('Officer workspace')).toBeInTheDocument()})
  it('shows signed-in name, role and initials',()=>{renderShell(['MANAGER']);expect(screen.getByText('Test User')).toBeInTheDocument();expect(screen.getByText('Department Manager')).toBeInTheDocument();expect(screen.getByText('TU')).toBeInTheDocument()})
  it('opens the correct admin group on a direct nested route',()=>{renderShell(['SUPER_ADMIN'],undefined,'/admin/priority');expect(sidebar().getByRole('button',{name:'Administration'})).toHaveAttribute('aria-expanded','true');expect(sidebar().getByRole('link',{name:'Priority & SLA policies'})).toHaveAttribute('aria-current','page')})
  it('shows the current breadcrumb',()=>{renderShell(['SUPER_ADMIN'],undefined,'/admin/departments');expect(screen.getByText('Platform administration / Administration / Departments')).toBeInTheDocument()})
  it('selects only Team workload or Reports on the shared route',async()=>{
    renderShell(['MANAGER'],undefined,'/manager/reports?view=team')
    expect(sidebar().getByRole('link',{name:'Team workload'})).toHaveAttribute('aria-current','page')
    expect(sidebar().getByRole('link',{name:'Reports'})).not.toHaveAttribute('aria-current')
    await userEvent.click(sidebar().getByRole('link',{name:'Reports'}))
    expect(sidebar().getByRole('link',{name:'Reports'})).toHaveAttribute('aria-current','page')
    expect(sidebar().getByRole('link',{name:'Team workload'})).not.toHaveAttribute('aria-current')
  })
  it('does not select My complaints when creating a complaint',()=>{renderShell(['CITIZEN'],undefined,'/complaints/new');expect(sidebar().getByRole('link',{name:'New complaint'})).toHaveAttribute('aria-current','page');expect(sidebar().getByRole('link',{name:'My complaints'})).not.toHaveAttribute('aria-current')})
  it.each(['CITIZEN','OFFICER','MANAGER','SUPER_ADMIN'])('signs out %s',async role=>{
    const logout=renderShell([role]);await userEvent.click(sidebar().getByRole('button',{name:'Sign out'}));expect(await screen.findByText('signed out page')).toBeInTheDocument();expect(logout).toHaveBeenCalledOnce()
  })
  it('has a skip link and notifications control',()=>{renderShell(['CITIZEN']);expect(screen.getByRole('link',{name:'Skip to content'})).toHaveAttribute('href','#content');expect(screen.getByRole('button',{name:'Open notifications'})).toBeEnabled()})
  it('opens mobile menu and closes it with Escape',async()=>{renderShell(['CITIZEN']);const button=screen.getByRole('button',{name:'Menu'});await userEvent.click(button);expect(button).toHaveAttribute('aria-expanded','true');await userEvent.keyboard('{Escape}');expect(button).toHaveAttribute('aria-expanded','false')})
})

it.each(['CITIZEN','OFFICER','MANAGER','SUPER_ADMIN'])('has the simplified dropdown and accessible sign-out for %s', async role => {
  const logout = renderShell([role])
  const trigger = screen.getByLabelText('Account menu')
  const menu = trigger.closest('details')!
  expect(menu).not.toHaveAttribute('open')
  await userEvent.click(trigger)
  expect(menu).toHaveAttribute('open')
  const dropdown = within(menu)
  expect(dropdown.getAllByRole('link').map(link => link.textContent)).toEqual(['Account settings','Help & support'])
  expect(dropdown.queryByRole('link',{name:'Active sessions'})).not.toBeInTheDocument()
  expect(dropdown.queryByRole('link',{name:'Browser alerts'})).not.toBeInTheDocument()
  await userEvent.keyboard('{Escape}')
  expect(menu).not.toHaveAttribute('open')
  await userEvent.click(trigger)
  await userEvent.click(dropdown.getByRole('button',{name:'Sign out'}))
  expect(await screen.findByText('signed out page')).toBeInTheDocument()
  expect(logout).toHaveBeenCalledOnce()
})
