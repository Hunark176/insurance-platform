import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { Modal } from './Modal'

describe('Modal', () => {
  it('renders under body so it does not inherit the styles of the element it is used in', () => {
    render(
      <table>
        <tbody>
          <tr>
            <td className="whitespace-nowrap" data-testid="cell">
              <Modal open title="Titel" onClose={vi.fn()}>
                Inhalt
              </Modal>
            </td>
          </tr>
        </tbody>
      </table>,
    )

    const dialog = screen.getByRole('dialog')
    expect(screen.getByTestId('cell')).not.toContainElement(dialog)
    expect(document.body).toContainElement(dialog)
  })

  it('closes with Escape and with the close button', async () => {
    const onClose = vi.fn()
    render(
      <Modal open title="Titel" onClose={onClose}>
        Inhalt
      </Modal>,
    )

    await userEvent.keyboard('{Escape}')
    await userEvent.click(screen.getByRole('button', { name: 'Dialog schließen' }))

    expect(onClose).toHaveBeenCalledTimes(2)
  })

  it('renders nothing while closed', () => {
    render(
      <Modal open={false} title="Titel" onClose={vi.fn()}>
        Inhalt
      </Modal>,
    )

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })
})
