import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import Modal from './Modal'

describe('Modal', () => {
  it('is an accessible dialog and focuses the first field', () => {
    render(<Modal title="Add thing" onClose={() => {}}><label>Name<input /></label><button type="button">Save</button></Modal>)
    expect(screen.getByRole('dialog', { name: 'Add thing' })).toHaveAttribute('aria-modal', 'true')
    expect(screen.getByLabelText('Name')).toHaveFocus()
  })

  it('closes with Escape, the close button and the backdrop, but not when clicking inside', async () => {
    const onClose = vi.fn()
    render(<Modal title="Add thing" onClose={onClose}><input aria-label="Name" /></Modal>)

    await userEvent.click(screen.getByLabelText('Name'))
    expect(onClose).not.toHaveBeenCalled()

    await userEvent.keyboard('{Escape}')
    expect(onClose).toHaveBeenCalledTimes(1)

    await userEvent.click(screen.getByRole('button', { name: 'Close dialog' }))
    expect(onClose).toHaveBeenCalledTimes(2)

    await userEvent.click(document.querySelector('.overlay') as HTMLElement)
    expect(onClose).toHaveBeenCalledTimes(3)
  })

  it('keeps Tab inside the dialog', async () => {
    render(<Modal title="Add thing" onClose={() => {}}><button type="button">Save</button></Modal>)
    const close = screen.getByRole('button', { name: 'Close dialog' })
    const save = screen.getByRole('button', { name: 'Save' })
    save.focus()
    await userEvent.tab()
    expect(close).toHaveFocus() // wrapped from the last control back to the first
    await userEvent.tab({ shift: true })
    expect(save).toHaveFocus()
  })
})
