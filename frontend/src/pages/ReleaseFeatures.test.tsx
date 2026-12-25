import {act,render,renderHook,screen,within,waitFor} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {afterEach,expect,it,vi} from 'vitest'
import {MemoryRouter} from 'react-router-dom'
import {AuthContext} from '../auth/AuthContext'
import {fakeAuth,jsonResponse,mockApi} from '../test/utils'
import AdminNotificationSettingsPage from './admin/AdminNotificationSettingsPage'
import SessionsPage from './SessionsPage'
import SupportPanel from './public/SupportPanel'
import {usePortalAlerts} from '../layout/usePortalAlerts'

afterEach(()=>{vi.unstubAllGlobals();vi.restoreAllMocks()})
const auth=fakeAuth({status:'authenticated',user:{id:'test-user',email:'citizen@demo.example',displayName:'Demo',roles:['CITIZEN'],phone:null,department:null}})
it('loads and saves versioned automatic closure settings',async()=>{
 const cfg={templates:[{eventType:'AUTO_CLOSED',label:'Complaint closed',version:0}],closure:{enabled:true,reminderDays:5,closureDays:7,version:0}}
 const mock=mockApi({'GET /api/v1/admin/notification-settings':()=>jsonResponse(cfg),'PUT /api/v1/admin/notification-settings/closure':(_url,init)=>{
  const req=JSON.parse(String(init.body));expect(req).toEqual({...cfg.closure,enabled:false});cfg.closure={...req,version:1};return jsonResponse(cfg)
 }})
 render(<MemoryRouter initialEntries={['/admin/notification-settings?tab=closure']}><AdminNotificationSettingsPage/></MemoryRouter>)
 await userEvent.click(await screen.findByRole('checkbox',{name:'Enable automatic closure'}))
 await userEvent.click(screen.getByRole('button',{name:'Save closure settings'}))
 await waitFor(()=>expect(mock.mock.calls.some(([p,init])=>String(p).endsWith('/closure')&&init?.method==='PUT')).toBe(true))
 expect(screen.getByRole('checkbox',{name:'Enable automatic closure'})).not.toBeChecked()
})
it('shows own sessions and revokes a selected other session',async()=>{
 const startedAt='2026-12-25T01:00:00Z'
 const active={id:'current',startedAt,lastRenewedAt:startedAt,expiresAt:'2027-01-01T01:00:00Z',current:true}
 let sessions=[active,{...active,id:'other',current:false}]
 const mock=mockApi({'GET /api/v1/me/sessions':()=>jsonResponse(sessions),'DELETE /api/v1/me/sessions/other':()=>{sessions=[active];return new Response(null,{status:204})}})
 vi.spyOn(window,'confirm').mockReturnValue(true)
 render(<MemoryRouter><AuthContext.Provider value={auth}><SessionsPage/></AuthContext.Provider></MemoryRouter>)
 const row=await screen.findByRole('row',{name:/Other session/})
 await userEvent.click(within(row).getByRole('button',{name:'End session'}))
 await waitFor(()=>expect(screen.queryByText('Other session')).not.toBeInTheDocument())
 expect(mock.mock.calls.some(([p,init])=>String(p).endsWith('/other')&&init?.method==='DELETE')).toBe(true)
})
it('sends a signed-in support ticket and displays receipt',async()=>{
 const ticket={id:'s1',subject:'Demo question',body:'Fictional portal support request.',createdAt:'2026-12-25T01:00:00Z',version:0}
 let items:typeof ticket[]=[]
 const mock=mockApi({'GET /api/v1/support?page=0':()=>jsonResponse({items,hasNext:false}),'POST /api/v1/support':(_url,init)=>{
  expect(JSON.parse(String(init.body))).toEqual({subject:ticket.subject,body:ticket.body});items=[ticket];return jsonResponse(ticket,201)
 }})
 render(<MemoryRouter><AuthContext.Provider value={auth}><SupportPanel/></AuthContext.Provider></MemoryRouter>)
 await userEvent.type(await screen.findByLabelText('Subject'),ticket.subject)
 await userEvent.type(screen.getByLabelText('Message'),ticket.body)
 await userEvent.click(screen.getByRole('button',{name:'Send message'}))
 expect(await screen.findByRole('status')).toHaveTextContent('Support message received')
 await screen.findByText(ticket.subject)
 expect(mock.mock.calls.some(([p,init])=>p==='/api/v1/support'&&init?.method==='POST')).toBe(true)
})
it('requests permission and shows only a generic browser alert for a new unread count',async()=>{
 let unread=0
 mockApi({'GET /api/v1/notifications/unread-count':()=>jsonResponse({unreadCount:unread})})
 const showNotification=vi.fn().mockResolvedValue(undefined)
 const register=vi.fn().mockResolvedValue({active:{},showNotification})
 const previous=Object.getOwnPropertyDescriptor(navigator,'serviceWorker')
 Object.defineProperty(navigator,'serviceWorker',{configurable:true,value:{register}})
 vi.stubGlobal('isSecureContext',true)
 vi.stubGlobal('Notification',{permission:'granted',requestPermission:vi.fn().mockResolvedValue('granted')})
 try{
  const {result,unmount}=renderHook(()=>usePortalAlerts('u1','/'))
  await waitFor(()=>expect(result.current.unread).toBe(0))
  await act(async()=>{await result.current.toggle()})
  await waitFor(()=>expect(result.current.enabled).toBe(true))
  unread=1
  act(()=>window.dispatchEvent(new Event('civicconnect-notifications-changed')))
  await waitFor(()=>expect(showNotification).toHaveBeenCalledWith('CivicConnect',{body:'You have a new portal update. Open the notification inbox.',tag:'civicconnect-inbox'}))
  unmount()
 }finally{if(previous)Object.defineProperty(navigator,'serviceWorker',previous);else Reflect.deleteProperty(navigator,'serviceWorker')}
})
