import { render,screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach,expect,it,vi } from 'vitest'
import { mockApi,jsonResponse,bodyOf } from '../test/utils'
import { ForgotPasswordPage, ResetPasswordPage } from './PasswordResetPages'
afterEach(()=>vi.unstubAllGlobals())
it('keeps production reset unavailable without implying that mail was delivered',async()=>{
 mockApi({'GET /api/v1/auth/password-reset/status':()=>jsonResponse({enabled:false})})
 render(<MemoryRouter><ForgotPasswordPage/></MemoryRouter>)
 expect(await screen.findByText(/Email delivery is not configured/)).toBeInTheDocument()
 expect(screen.queryByRole('button',{name:'Request reset link'})).not.toBeInTheDocument()
})
it('requests demo reset with a generic response',async()=>{
 const api=mockApi({'GET /api/v1/auth/password-reset/status':()=>jsonResponse({enabled:true}),'POST /api/v1/auth/password-reset/request':()=>new Response(null,{status:202})})
 render(<MemoryRouter><ForgotPasswordPage/></MemoryRouter>)
 await userEvent.type(await screen.findByLabelText('Email'),'demo@example.test')
 await userEvent.click(screen.getByRole('button',{name:'Request reset link'}))
 expect(await screen.findByText(/If the account is eligible/)).toBeInTheDocument()
 expect(bodyOf(api,'POST /api/v1/auth/password-reset/request')).toEqual({email:'demo@example.test'})
})
it('shows invalid reset link without offering a password form',()=>{
 render(<MemoryRouter initialEntries={['/reset-password#token=bad']}><ResetPasswordPage/></MemoryRouter>)
 expect(screen.getByRole('alert')).toHaveTextContent('This reset link is invalid.')
 expect(screen.queryByLabelText('New password')).not.toBeInTheDocument()
})
