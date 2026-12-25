import { render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, expect, it, vi } from 'vitest'
import { jsonResponse } from '../../test/utils'
import ReportsPage from './ReportsPage'

afterEach(()=>vi.unstubAllGlobals())
it.each(['SUPER_ADMIN','MANAGER'] as const)('groups all report metrics for %s without changing numeric outcomes', async view=>{
 const data={from:'2026-11-27',to:'2026-12-26',departments:[{name:'Roads',total:1,active:0,resolved:1,rejected:0}],categories:[],team:[],outcomes:{tracked:1,legacy:0,responseMet:1,responseBreached:0,resolutionMet:1,resolutionBreached:0,escalated:0,feedbackCount:0,averageRating:null}}
 vi.stubGlobal('fetch',vi.fn(async()=>jsonResponse(data)))
 render(<MemoryRouter><ReportsPage view={view}/></MemoryRouter>)
 for(const section of ['SLA overview','Service performance','Citizen feedback']) expect(await screen.findByRole('heading',{name:section})).toBeInTheDocument()
 for(const [name,value] of [['Tracked SLA cycles','1'],['Upgrade baselines','0'],['Response met','1'],['Response breached','0'],['Resolution met','1'],['Resolution breached','0'],['Escalated complaints','0'],['Feedback responses','0'],['Average rating','—']]) {
  const metric = screen.getByText(name,{exact:true}).closest('.report-metric') as HTMLElement
  expect(within(metric).getByText(value,{exact:true})).toBeInTheDocument()
 }
 expect(screen.getByRole('button',{name:'Export summary CSV'})).toBeEnabled()
 expect(screen.getByRole('button',{name:'Apply period'})).toBeEnabled()
})
