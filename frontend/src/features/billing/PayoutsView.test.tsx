import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { authStore, toBasicToken } from '@/features/auth/authStore'
import { PayoutsView } from './PayoutsView'

const { fetchPayouts, executePayout } = vi.hoisted(() => ({
  fetchPayouts: vi.fn(),
  executePayout: vi.fn(),
}))
vi.mock('@/api/billingService', () => ({ fetchPayouts, executePayout }))

const page = {
  content: [
    {
      id: '00000000-0000-7000-8000-00000000000a',
      claimId: '00000000-0000-7000-8000-00000000001c',
      policyId: '00000000-0000-7000-8000-000000000032',
      amount: 450,
      currency: 'EUR',
      status: 'CREATED',
    },
    {
      id: '00000000-0000-7000-8000-00000000000b',
      claimId: '00000000-0000-7000-8000-00000000001d',
      policyId: '00000000-0000-7000-8000-000000000033',
      amount: 120,
      currency: 'EUR',
      status: 'EXECUTED',
    },
  ],
  page: 0,
  size: 25,
  totalElements: 2,
  totalPages: 1,
  first: true,
  last: true,
}

function login(role: 'ADMIN' | 'CLERK') {
  authStore.setSession({
    username: role.toLowerCase(),
    roles: [role],
    token: toBasicToken('u', 'p'),
    customerNumber: null,
  })
}

describe('PayoutsView', () => {
  beforeEach(() => {
    fetchPayouts.mockReset().mockResolvedValue(page)
    executePayout.mockReset().mockResolvedValue({ ...page.content[0], status: 'EXECUTED' })
  })
  afterEach(() => authStore.setSession(null))

  it('offers the payment only for payouts that are still open', async () => {
    login('ADMIN')
    render(<PayoutsView onLoginRequired={vi.fn()} />)

    expect(await screen.findByText('Zur Auszahlung bereit')).toBeInTheDocument()
    expect(screen.getByText('Ausgezahlt')).toBeInTheDocument()
    expect(screen.getAllByRole('button', { name: 'Auszahlen' })).toHaveLength(1)
  })

  it('lets the administrator execute a payout and reloads the list', async () => {
    login('ADMIN')
    render(<PayoutsView onLoginRequired={vi.fn()} />)
    await userEvent.click(await screen.findByRole('button', { name: 'Auszahlen' }))

    await waitFor(() =>
      expect(executePayout).toHaveBeenCalledWith('00000000-0000-7000-8000-00000000000a'),
    )
    expect(await screen.findByText(/wurde ausgeführt/)).toBeInTheDocument()
    await waitFor(() => expect(fetchPayouts).toHaveBeenCalledTimes(2))
  })

  it('disables the payment for a clerk', async () => {
    login('CLERK')
    render(<PayoutsView onLoginRequired={vi.fn()} />)

    expect(await screen.findByRole('button', { name: 'Auszahlen' })).toBeDisabled()
  })

  it('asks a visitor to log in', async () => {
    const onLoginRequired = vi.fn()
    render(<PayoutsView onLoginRequired={onLoginRequired} />)

    await userEvent.click(await screen.findByRole('button', { name: 'Auszahlen' }))

    expect(onLoginRequired).toHaveBeenCalled()
    expect(executePayout).not.toHaveBeenCalled()
  })

  it('shows the reason when the payment fails', async () => {
    login('ADMIN')
    executePayout.mockRejectedValue(new Error('boom'))
    render(<PayoutsView onLoginRequired={vi.fn()} />)

    await userEvent.click(await screen.findByRole('button', { name: 'Auszahlen' }))

    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })
})
