import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, it, vi } from 'vitest'
import { EmptyState, Pagination } from './ListControls'

it('hides pagination for a single page while retaining an independent refresh action', async () => {
  const refresh = vi.fn()
  render(<Pagination page={0} hasNext={false} onPage={vi.fn()} onRefresh={refresh}/>)
  expect(screen.queryByRole('navigation', { name: 'Pagination' })).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', {name:'Refresh'}))
  expect(refresh).toHaveBeenCalledOnce()
})
it('provides named arrow controls and never invents a total page count', async () => {
  const onPage=vi.fn()
  const {rerender}=render(<Pagination page={0} hasNext onPage={onPage}/>)
  expect(screen.getByRole('button',{name:'Previous page'})).toBeDisabled()
  await userEvent.click(screen.getByRole('button',{name:'Next page'}))
  expect(onPage).toHaveBeenCalledWith(1)
  rerender(<Pagination page={1} hasNext={false} onPage={onPage}/>)
  expect(screen.getByText('Page 2')).toBeInTheDocument()
  expect(screen.getByRole('button',{name:'Next page'})).toBeDisabled()
  await userEvent.click(screen.getByRole('button',{name:'Previous page'}))
  expect(onPage).toHaveBeenLastCalledWith(0)
})
it('renders the empty state with a readable message',()=>{
  render(<EmptyState title="No notifications." icon="bell"/>)
  expect(screen.getByRole('status')).toHaveTextContent('No notifications.')
})
