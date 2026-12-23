import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { authStore, toBasicToken } from '@/features/auth/authStore'
import type { Policy, PolicyPage } from '@/types/policy'
import { ReportClaimDialog } from './ReportClaimDialog'

const { fetchPolicies, createClaim } = vi.hoisted(() => ({
  fetchPolicies: vi.fn(),
  createClaim: vi.fn(),
}))
vi.mock('@/api/policyService', () => ({ fetchPolicies }))
vi.mock('@/api/claimService', () => ({ createClaim }))

function policy(
  id: string,
  customerNumber: string,
  customerName: string,
  claimTypes: Policy['claimTypes'] = ['AUTO'],
): Policy {
  return {
    id,
    customerId: id,
    customerNumber,
    customerName,
    productId: '00000000-0000-7000-8000-000000000001',
    productName: 'Kfz-Versicherung Komfort',
    validFrom: '2026-01-01',
    validTo: '2026-12-31',
    coverageLimit: 120000,
    premium: 684,
    status: 'ACTIVE',
    cancelledOn: null,
    annualAggregateLimit: null,
    claimTypes,
  }
}

const page: PolicyPage = {
  content: [
    policy('00000000-0000-7000-8000-000000000001', 'DEMO-1001', 'Anna Schneider'),
    policy('00000000-0000-7000-8000-000000000002', 'DEMO-1002', 'Ben Wagner', [
      'HOME',
      'LIABILITY',
    ]),
  ],
  page: 0,
  size: 100,
  totalElements: 2,
  totalPages: 1,
  first: true,
  last: true,
}

describe('ReportClaimDialog', () => {
  beforeEach(() => {
    fetchPolicies.mockReset().mockResolvedValue(page)
    createClaim.mockReset()
  })

  it('offers customers only their own policies', async () => {
    authStore.setSession({
      username: 'customer',
      roles: ['CUSTOMER'],
      token: toBasicToken('customer', 'customer'),
      customerNumber: 'DEMO-1001',
    })
    render(<ReportClaimDialog open onClose={vi.fn()} onReported={vi.fn()} />)

    await waitFor(() =>
      expect(screen.getAllByRole('option', { name: /#00000001/ })).toHaveLength(1),
    )
    expect(screen.queryByRole('option', { name: /Ben Wagner/ })).not.toBeInTheDocument()
  })

  it('sends the claim with the same idempotency key on a retry', async () => {
    authStore.setSession({
      username: 'clerk',
      roles: ['CLERK'],
      token: toBasicToken('clerk', 'clerk'),
    })
    createClaim
      .mockRejectedValueOnce(new Error('network down'))
      .mockResolvedValueOnce({ id: '00000000-0000-7000-8000-000000000063' })
    const onReported = vi.fn()
    render(<ReportClaimDialog open onClose={vi.fn()} onReported={onReported} />)
    await screen.findByRole('option', { name: /Ben Wagner/ })

    await userEvent.type(screen.getByLabelText('Betrag in Euro'), '250')
    await userEvent.click(screen.getByRole('button', { name: 'Schaden melden' }))
    await screen.findByRole('alert')
    await userEvent.click(screen.getByRole('button', { name: 'Schaden melden' }))

    await waitFor(() =>
      expect(onReported).toHaveBeenCalledWith({ id: '00000000-0000-7000-8000-000000000063' }),
    )
    expect(createClaim).toHaveBeenCalledTimes(2)
    const [firstRequest, firstKey] = createClaim.mock.calls[0]
    const [, secondKey] = createClaim.mock.calls[1]
    expect(firstRequest).toMatchObject({
      policyId: '00000000-0000-7000-8000-000000000001',
      customerNumber: 'DEMO-1001',
      amount: 250,
    })
    expect(secondKey).toBe(firstKey)
  })

  it('offers only the claim types of the selected policy and resets a choice that does not fit', async () => {
    authStore.setSession({
      username: 'clerk',
      roles: ['CLERK'],
      token: toBasicToken('clerk', 'clerk'),
    })
    createClaim.mockResolvedValue({ id: '00000000-0000-7000-8000-000000000063' })
    render(<ReportClaimDialog open onClose={vi.fn()} onReported={vi.fn()} />)
    await screen.findByRole('option', { name: /Ben Wagner/ })
    const claimTypeSelect = screen.getByLabelText('Schadenart')

    expect(
      within(claimTypeSelect)
        .getAllByRole('option')
        .map((option) => option.textContent),
    ).toEqual(['Kfz'])

    await userEvent.selectOptions(
      screen.getByLabelText('Police'),
      '00000000-0000-7000-8000-000000000002',
    )

    expect(
      within(claimTypeSelect)
        .getAllByRole('option')
        .map((option) => option.textContent),
    ).toEqual(['Hausrat / Wohngebäude', 'Haftpflicht'])
    expect(claimTypeSelect).toHaveValue('HOME')

    await userEvent.selectOptions(claimTypeSelect, 'LIABILITY')
    await userEvent.type(screen.getByLabelText('Betrag in Euro'), '100')
    await userEvent.click(screen.getByRole('button', { name: 'Schaden melden' }))

    await waitFor(() => expect(createClaim).toHaveBeenCalledTimes(1))
    expect(createClaim.mock.calls[0][0]).toMatchObject({
      policyId: '00000000-0000-7000-8000-000000000002',
      claimType: 'LIABILITY',
    })

    // Back to the first policy: the previous choice (LIABILITY) is no longer offered.
    await userEvent.selectOptions(
      screen.getByLabelText('Police'),
      '00000000-0000-7000-8000-000000000001',
    )
    expect(claimTypeSelect).toHaveValue('AUTO')
  })
})
