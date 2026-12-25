import { render,screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach,expect,it,vi } from 'vitest'
import { mockApi,jsonResponse } from '../../test/utils'
import SlaMonitorPage from './SlaMonitorPage'
afterEach(()=>vi.unstubAllGlobals())
it('filters department SLA escalations and links scoped complaints',async()=>{
 const row={id:'c1',reference:'CSP-TEST',title:'Example',status:'UNDER_REVIEW',priority:'NORMAL',department:'Roads',responseDueAt:'2026-12-25T10:00:00Z',level:1,paused:false,cycle:1,legacy:false,responseState:'BREACHED',resolutionState:'ON_TRACK'}
 const data={items:[row],page:0,hasNext:false,approaching:0,breached:1,escalated:1,paused:0}
 mockApi({'GET /api/v1/sla/monitor?view=MANAGER&filter=ALL&page=0':()=>jsonResponse(data),'GET /api/v1/sla/monitor?view=MANAGER&filter=ESCALATED&page=0':()=>jsonResponse(data)})
 render(<MemoryRouter><SlaMonitorPage view="MANAGER"/></MemoryRouter>)
 expect(await screen.findByRole('link',{name:'CSP-TEST'})).toHaveAttribute('href','/manager/complaints/c1')
 await userEvent.selectOptions(screen.getByLabelText('Filter'),'ESCALATED')
 expect(await screen.findByText('Level 1')).toBeInTheDocument()
})
