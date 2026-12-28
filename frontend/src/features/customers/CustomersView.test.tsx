import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { fetchCustomerHistory } from '@/api/auditService'
import { CustomersView } from './CustomersView'

const ID = '00000000-0000-7000-8000-000000000001'
const auth = vi.hoisted(() => ({ admin: true }))

vi.mock('@/features/auth/useAuth', () => ({
  useAuth: () => ({ hasAnyRole: () => auth.admin }),
}))
vi.mock('@/api/customerService', () => ({
  fetchCustomers: vi.fn().mockResolvedValue({
    content: [
      {
        id: '00000000-0000-7000-8000-000000000001',
        customerNumber: 'DEMO-1001',
        displayName: 'Anna Schneider',
        email: 'anna@example.com',
        active: true,
      },
    ],
    totalElements: 1,
    totalPages: 1,
  }),
}))
vi.mock('@/api/auditService', () => ({
  fetchCustomerHistory: vi.fn().mockResolvedValue({
    content: [
      {
        id: '00000000-0000-7000-8000-000000000009',
        occurredAt: '2026-12-01T10:00:00Z',
        actor: 'clerk',
        action: 'CREATED',
        entityType: 'POLICY',
        entityId: '00000000-0000-7000-8000-000000000002',
        requestId: null,
        summary: 'status=ACTIVE',
      },
    ],
    totalElements: 1,
  }),
}))

describe('CustomersView', () => {
  beforeEach(() => {
    auth.admin = true
  })

  it('reveals the customer id when the row is clicked', async () => {
    render(<CustomersView />)

    await userEvent.click(await screen.findByText('Anna Schneider'))
    expect(screen.getByText(ID)).toBeInTheDocument()

    await userEvent.click(screen.getByText('Anna Schneider'))
    expect(screen.queryByText(ID)).not.toBeInTheDocument()
  })

  it('opens the audit history of the customer for the administrator', async () => {
    render(<CustomersView />)

    await userEvent.click(
      await screen.findByRole('button', { name: 'Verlauf von Kunde DEMO-1001' }),
    )

    expect(fetchCustomerHistory).toHaveBeenCalledWith(ID, 0, 100)
    expect(await screen.findByText(/^Police #/)).toBeInTheDocument()
  })

  it('offers no audit history to other roles', async () => {
    auth.admin = false
    render(<CustomersView />)

    await screen.findByText('Anna Schneider')
    expect(screen.queryByRole('button', { name: /Verlauf/ })).not.toBeInTheDocument()
  })
})
