import { render, screen, within, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, expect, it, vi } from 'vitest'
import { MemoryRouter } from 'react-router-dom'
import App from '../App'
import { AuthProvider, AuthContext } from '../auth/AuthContext'
import { setAccessToken } from '../api/tokenStore'
import { fakeAuth, jsonResponse, problemResponse, mockApi } from '../test/utils'
import ProfilePage from './ProfilePage'
import ReportsPage from './reporting/ReportsPage'

afterEach(()=>{vi.unstubAllGlobals();vi.restoreAllMocks();setAccessToken(null)})
const me={id:'u1',email:'citizen@test.example',displayName:'Synthetic User',phone:null,roles:['CITIZEN'],department:null}
const profile={account:me,address:null,preferredLanguage:'te',version:0}

it.each(['CITIZEN','OFFICER','MANAGER','SUPER_ADMIN'])('logs in as %s, visits account security and signs out',async role=>{
  const user={...me,roles:[role],department:role==='OFFICER'||role==='MANAGER'?{id:'d1',code:'ROADS',name:'Roads'}:null}
  const fetch=mockApi({
    'POST /api/v1/auth/refresh':()=>problemResponse(401,'INVALID_REFRESH_TOKEN','No session'),
    'POST /api/v1/auth/login':()=>jsonResponse({accessToken:'token',tokenType:'Bearer',expiresInSeconds:900}),
    'GET /api/v1/me':()=>jsonResponse(user),
    ['GET /api/v1/dashboard?view='+role]:()=>jsonResponse({statusCounts:{},recent:[],workload:[]}),
    ['GET /api/v1/sla/monitor?view='+role+'&filter=ALL&page=0']:()=>jsonResponse({items:[],approaching:0,breached:0,escalated:0,paused:0}),
    'GET /api/v1/notifications/unread-count':()=>jsonResponse({unreadCount:0}),
    'GET /api/v1/me/profile':()=>jsonResponse({...profile,account:user}),
    'GET /api/v1/me/sessions':()=>jsonResponse([]),
    'POST /api/v1/auth/logout':()=>new Response(null,{status:204}),
  })
  render(<MemoryRouter initialEntries={['/login']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
  await userEvent.type(await screen.findByLabelText('Email address'),user.email)
  await userEvent.type(screen.getByLabelText('Password'),'SyntheticPass#2026')
  await userEvent.click(screen.getByRole('button',{name:'Log in'}))
  await screen.findByRole('heading',{name:'Welcome, Synthetic'})
  const side=await screen.findByRole('complementary',{name:'Main navigation'})
  await userEvent.click(within(side).getByRole('link',{name:'Account settings'}))
  await screen.findByLabelText('Display name')
  const tabs=screen.getByRole('navigation',{name:'Account settings sections'})
  await userEvent.click(within(tabs).getByRole('link',{name:'Change password'}))
  expect(await screen.findByLabelText('Current password')).toBeInTheDocument()
  await userEvent.click(within(tabs).getByRole('link',{name:'Active sessions'}))
  await screen.findByRole('table')
  expect(within(side).getByRole('link',{name:'Account settings'})).toHaveAttribute('aria-current','page')
  await userEvent.click(within(screen.getByRole('navigation',{name:'Account settings sections'})).getByRole('link',{name:'Browser alerts'}))
  expect(await screen.findByRole('heading',{name:'Browser alerts'})).toBeInTheDocument()
  await userEvent.click(within(side).getByRole('button',{name:'Sign out'}))
  expect(await screen.findByRole('heading',{name:'You’ve signed out'})).toBeInTheDocument()
  await waitFor(()=>expect(fetch).toHaveBeenCalledWith('/api/v1/auth/logout',expect.objectContaining({method:'POST'})))
})

it('removes the language choice without overwriting existing stored preference',async()=>{
  const fetch=mockApi({'GET /api/v1/me/profile':()=>jsonResponse(profile),'PUT /api/v1/me/profile':(_url,init)=>{
    expect(JSON.parse(String(init.body)).preferredLanguage).toBe('te')
    return jsonResponse({...profile,version:1})
  }})
  render(<MemoryRouter initialEntries={['/profile']}><AuthContext.Provider value={fakeAuth({status:'authenticated',user:me})}><ProfilePage/></AuthContext.Provider></MemoryRouter>)
  await screen.findByLabelText('Display name')
  expect(screen.queryByLabelText(/Preferred language/i)).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole('button',{name:'Save profile'}))
  await screen.findByText(/Profile saved/)
  expect(fetch).toHaveBeenCalledWith('/api/v1/me/profile',expect.objectContaining({method:'PUT'}))
})

it('separates team workload from reports and period-filtered export',async()=>{
  const report={from:'2026-11-26',to:'2026-12-25',departments:[],categories:[],team:[{id:'o1',email:'officer@test.example',active:3,waiting:1,resolved:2}],outcomes:{tracked:6,legacy:0,responseMet:3,responseBreached:0,resolutionMet:2,resolutionBreached:1,escalated:1,feedbackCount:0}}
  vi.stubGlobal('fetch',vi.fn(async(url:string)=>{expect(url).toContain('/api/v1/reports/summary?view=MANAGER');return jsonResponse(report)}))
  const team=render(<MemoryRouter initialEntries={['/manager/reports?view=team']}><ReportsPage view="MANAGER"/></MemoryRouter>)
  expect(await screen.findByText('officer@test.example')).toBeInTheDocument()
  expect(screen.queryByLabelText('From date')).not.toBeInTheDocument()
  expect(screen.queryByRole('button',{name:'Export summary CSV'})).not.toBeInTheDocument()
  team.unmount()
  render(<MemoryRouter initialEntries={['/manager/reports']}><ReportsPage view="MANAGER"/></MemoryRouter>)
  expect(await screen.findByRole('button',{name:'Export summary CSV'})).toBeInTheDocument()
  expect(screen.queryByText('officer@test.example')).not.toBeInTheDocument()
  expect(screen.getByLabelText('From date')).toBeInTheDocument()
})
