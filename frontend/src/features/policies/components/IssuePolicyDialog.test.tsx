import { configure, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { IssuePolicyDialog } from './IssuePolicyDialog'

const { fetchCustomers, fetchProducts, checkUnderwriting, issuePolicy } = vi.hoisted(() => ({
  fetchCustomers: vi.fn(),
  fetchProducts: vi.fn(),
  checkUnderwriting: vi.fn(),
  issuePolicy: vi.fn(),
}))
vi.mock('@/api/customerService', () => ({ fetchCustomers }))
vi.mock('@/api/productService', () => ({ fetchProducts }))
vi.mock('@/api/underwritingService', () => ({ checkUnderwriting }))
vi.mock('@/api/policyService', () => ({ issuePolicy }))

// The dialog loads two lists and runs a debounced check; give slow machines and CI more time.
vi.setConfig({ testTimeout: 20000 })
configure({ asyncUtilTimeout: 5000 })

const CUSTOMER = '00000000-0000-7000-8000-000000000001'
const PRODUCT = '00000000-0000-7000-8000-000000000002'

describe('IssuePolicyDialog', () => {
  beforeEach(() => {
    fetchCustomers.mockReset().mockResolvedValue({
      content: [
        {
          id: CUSTOMER,
          customerNumber: 'DEMO-1001',
          displayName: 'Anna Schneider',
          email: 'a@x.test',
          active: true,
        },
      ],
    })
    fetchProducts.mockReset().mockResolvedValue([
      {
        id: PRODUCT,
        code: 'HAUSRAT-PLUS',
        name: 'Hausratversicherung Plus',
        coverageLimit: 100000,
        premium: 129,
        active: true,
        annualAggregateFactor: null,
        claimTypes: ['HOME'],
      },
    ])
    checkUnderwriting.mockReset()
    issuePolicy.mockReset()
  })

  async function choose() {
    await screen.findByRole('option', { name: /Anna Schneider/ })
    await userEvent.selectOptions(screen.getByLabelText('Kunde'), CUSTOMER)
    await userEvent.selectOptions(screen.getByLabelText('Produkt'), PRODUCT)
  }

  it('shows the claim types of the chosen product and issues an eligible policy', async () => {
    checkUnderwriting.mockResolvedValue({
      customerId: CUSTOMER,
      productId: PRODUCT,
      eligible: true,
      reason: 'Eligible for issue',
    })
    issuePolicy.mockResolvedValue({
      id: '00000000-0000-7000-8000-000000000009',
      customerName: 'Anna Schneider',
    })
    const onIssued = vi.fn()
    render(<IssuePolicyDialog open onClose={vi.fn()} onIssued={onIssued} />)
    await choose()

    expect(await screen.findByText(/Zeichnungsprüfung ist bestanden/)).toBeInTheDocument()
    expect(screen.getByText('Hausrat / Wohngebäude')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Police ausstellen' }))

    await waitFor(() => expect(onIssued).toHaveBeenCalled())
    expect(issuePolicy.mock.calls[0][0]).toMatchObject({ customerId: CUSTOMER, productId: PRODUCT })
    expect(typeof issuePolicy.mock.calls[0][1]).toBe('string')
  })

  it('blocks issuing when underwriting rejects the combination', async () => {
    checkUnderwriting.mockResolvedValue({
      customerId: CUSTOMER,
      productId: PRODUCT,
      eligible: false,
      reason: 'Customer is inactive',
    })
    render(<IssuePolicyDialog open onClose={vi.fn()} onIssued={vi.fn()} />)
    await choose()

    expect(await screen.findByText(/kann nicht ausgestellt werden/)).toHaveTextContent(
      'nicht aktiv',
    )
    expect(screen.getByRole('button', { name: 'Police ausstellen' })).toBeDisabled()
    expect(issuePolicy).not.toHaveBeenCalled()
  })

  it('does not allow issuing before customer and product are chosen', async () => {
    render(<IssuePolicyDialog open onClose={vi.fn()} onIssued={vi.fn()} />)
    await screen.findByRole('option', { name: /Anna Schneider/ })

    expect(screen.getByRole('button', { name: 'Police ausstellen' })).toBeDisabled()
    expect(checkUnderwriting).not.toHaveBeenCalled()
  })
})
