import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach,expect,it,vi } from 'vitest'
import { mockApi,jsonResponse } from '../../test/utils'
import { UploadEvidence } from './AttachmentPanel'

afterEach(()=>vi.unstubAllGlobals())
it('validates selected evidence and sends multipart with a retry key while preserving complaint',async()=>{
 const api=mockApi({'POST /api/v1/complaints/c1/attachments?view=CITIZEN':()=>jsonResponse({id:'a1'},201)})
 const user=userEvent.setup({applyAccept:false})
 render(<UploadEvidence id="c1" view="CITIZEN"/>)
 const input=screen.getByLabelText(/Add evidence/)
 await user.upload(input,new File(['wrong'],'fake.txt',{type:'text/plain'}))
 expect(screen.getByRole('alert')).toHaveTextContent('Use JPEG, PNG or PDF')
 expect(screen.getByRole('button',{name:'Upload evidence'})).toBeDisabled()
 await user.upload(input,new File(['%PDF-1.4'],'sample.pdf',{type:'application/pdf'}))
 await user.click(screen.getByRole('button',{name:'Upload evidence'}))
 expect(await screen.findByRole('status')).toHaveTextContent('Evidence uploaded')
 const call=api.mock.calls.find(c=>c[0]==='/api/v1/complaints/c1/attachments?view=CITIZEN')
 expect(call?.[1]?.body).toBeInstanceOf(FormData)
 expect(call?.[1]?.headers).toHaveProperty('Idempotency-Key')
})
