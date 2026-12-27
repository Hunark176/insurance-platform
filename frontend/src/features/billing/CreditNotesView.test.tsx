import { render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { CreditNotesView } from './CreditNotesView'

const { fetchCreditNotes } = vi.hoisted(() => ({ fetchCreditNotes: vi.fn() }))
vi.mock('@/api/billingService', () => ({ fetchCreditNotes }))

const page = (content: unknown[]) => ({
  content,
  page: 0,
  size: 25,
  totalElements: content.length,
  totalPages: content.length === 0 ? 0 : 1,
  first: true,
  last: true,
})

describe('CreditNotesView', () => {
  beforeEach(() => {
    fetchCreditNotes.mockReset()
  })

  it('lists a credit note with the credited days and the amount', async () => {
    fetchCreditNotes.mockResolvedValue(
      page([
        {
          id: '01a2b8ca-ed91-75d9-be18-4e93664f562c',
          policyId: '00000000-0000-7000-8000-000000000005',
          customerId: '00000000-0000-7000-8000-000000000005',
          amount: 257.9,
          currency: 'EUR',
          creditedDays: 138,
          termDays: 366,
          createdAt: '2026-12-27T18:37:16Z',
        },
      ]),
    )

    render(<CreditNotesView />)

    expect(await screen.findByText('138 von 366 Tagen')).toBeInTheDocument()
    expect(screen.getByText(/257,90/)).toBeInTheDocument()
    expect(screen.getByText('#00000005')).toBeInTheDocument()
    expect(screen.getByText('1 Gutschrift insgesamt')).toBeInTheDocument()
  })

  it('explains how a credit note comes about when there is none yet', async () => {
    fetchCreditNotes.mockResolvedValue(page([]))

    render(<CreditNotesView />)

    expect(await screen.findByText('Noch keine Gutschriften')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Zu den Policen' })).toHaveAttribute(
      'href',
      '#/policies',
    )
  })

  it('shows the error when the list cannot be loaded', async () => {
    fetchCreditNotes.mockRejectedValue(new Error('offline'))

    render(<CreditNotesView />)

    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })
})
