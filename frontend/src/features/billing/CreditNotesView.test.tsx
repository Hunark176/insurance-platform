import { render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { CreditNotesView } from './CreditNotesView'

const { fetchCreditNotes, fetchPolicies } = vi.hoisted(() => ({
  fetchCreditNotes: vi.fn(),
  fetchPolicies: vi.fn(),
}))
vi.mock('@/api/billingService', () => ({ fetchCreditNotes }))
vi.mock('@/api/policyService', () => ({ fetchPolicies }))

const page = (content: unknown[]) => ({
  content,
  page: 0,
  size: 25,
  totalElements: content.length,
  totalPages: content.length === 0 ? 0 : 1,
  first: true,
  last: true,
})

const note = (n: number, policyId: string, customerId: string, amount: number, days: number) => ({
  id: `01a2b8ca-ed91-75d9-be18-4e93664f56${n}c`,
  policyId,
  customerId,
  amount,
  currency: 'EUR',
  creditedDays: days,
  termDays: 366,
  createdAt: '2026-12-27T18:37:16Z',
})

const policy = (id: string, customerId: string, name: string, number: string, product: string) => ({
  id,
  customerId,
  customerName: name,
  customerNumber: number,
  productName: product,
  cancelledOn: '2026-12-07',
})

describe('CreditNotesView', () => {
  beforeEach(() => {
    fetchCreditNotes.mockReset()
    fetchPolicies.mockReset()
  })

  it('shows each credit note with its customer, product and cancellation date', async () => {
    fetchCreditNotes.mockResolvedValue(
      page([
        note(1, 'p-0000000a', 'c-0000000a', 257.9, 138),
        note(2, 'p-0000000b', 'c-0000000b', 62.24, 335),
      ]),
    )
    fetchPolicies.mockResolvedValue(
      page([
        policy(
          'p-0000000a',
          'c-0000000a',
          'Emilia Becker',
          'DEMO-1005',
          'Kfz-Versicherung Komfort',
        ),
        policy('p-0000000b', 'c-0000000b', 'Paul Schwarz', 'DEMO-1012', 'Private Haftpflicht'),
      ]),
    )

    render(<CreditNotesView />)

    expect(await screen.findByText('Emilia Becker')).toBeInTheDocument()
    expect(screen.getByText('Paul Schwarz')).toBeInTheDocument()
    expect(screen.getByText('DEMO-1012')).toBeInTheDocument()
    expect(screen.getByText('Kfz-Versicherung Komfort')).toBeInTheDocument()
    expect(screen.getByText('138 von 366 Tagen')).toBeInTheDocument()
    expect(screen.getByText('335 von 366 Tagen')).toBeInTheDocument()
    expect(screen.getAllByText('07.12.2026')).toHaveLength(2)
    expect(screen.getByText('2 Gutschriften insgesamt')).toBeInTheDocument()
    expect(screen.getByText('Betroffene Kunden')).toBeInTheDocument()
    expect(screen.getByText(/320,14/)).toBeInTheDocument()
  })

  it('falls back to the customer id when the policy is not in the list', async () => {
    fetchCreditNotes.mockResolvedValue(page([note(1, 'p-unknown', 'c-12345678', 10, 5)]))
    fetchPolicies.mockResolvedValue(page([]))

    render(<CreditNotesView />)

    expect(await screen.findByText('Kunde #12345678')).toBeInTheDocument()
  })

  it('explains how a credit note comes about when there is none yet', async () => {
    fetchCreditNotes.mockResolvedValue(page([]))
    fetchPolicies.mockResolvedValue(page([]))

    render(<CreditNotesView />)

    expect(await screen.findByText('Noch keine Gutschriften')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Zu den Policen' })).toHaveAttribute(
      'href',
      '#/policies',
    )
  })

  it('shows the error when the list cannot be loaded', async () => {
    fetchCreditNotes.mockRejectedValue(new Error('offline'))
    fetchPolicies.mockResolvedValue(page([]))

    render(<CreditNotesView />)

    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })
})
