import {render, screen} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {MemoryRouter} from 'react-router-dom'
import {afterEach,expect,it,vi} from 'vitest'
import {mockApi,jsonResponse} from '../../test/utils'
import {AdminSupportPage} from './SupportPanel'
afterEach(()=>vi.unstubAllGlobals())
it('filters support inbox, renders empty state, and keeps refresh accessible',async()=>{
 const ticket={id:'s1',subject:'Synthetic support',body:'Example request',createdAt:'2026-12-25T01:00:00Z',resolvedAt:'2026-12-26T01:00:00Z',response:'Answered',version:1}
 mockApi({
  'GET /api/v1/admin/support?open=true&page=0':()=>jsonResponse({items:[],hasNext:false}),
  'GET /api/v1/admin/support?open=false&page=0':()=>jsonResponse({items:[ticket],hasNext:false})
 })
 render(<MemoryRouter><AdminSupportPage/></MemoryRouter>)
 expect(await screen.findByText('No open support requests.')).toBeInTheDocument()
 expect(screen.getByRole('button',{name:'Refresh'})).toBeEnabled()
 await userEvent.click(screen.getByRole('checkbox',{name:'Open requests only'}))
 expect(await screen.findByText('Synthetic support')).toBeInTheDocument()
 expect(screen.getByText('Answered',{selector:'.ticket-status'})).toBeInTheDocument()
 expect(screen.queryByRole('navigation',{name:'Pagination'})).not.toBeInTheDocument()
})
