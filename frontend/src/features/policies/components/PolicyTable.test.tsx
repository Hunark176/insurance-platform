import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Policy } from '@/types/policy'
import { PolicyTable } from './PolicyTable'

const ID = '00000000-0000-7000-8000-000000000001'
const policy: Policy = {
  id: ID,
  customerId: '00000000-0000-7000-8000-000000000001',
  customerNumber: 'DEMO-1001',
  customerName: 'Anna Schneider',
  productId: '00000000-0000-7000-8000-000000000001',
  productName: 'Privat-Komfortschutz',
  validFrom: '2026-05-18',
  validTo: '2027-05-18',
  coverageLimit: 100000,
  premium: 49.9,
  status: 'ACTIVE',
  cancelledOn: null,
  annualAggregateLimit: null,
  claimTypes: ['AUTO', 'HOME'],
}

function renderTable(onSort = vi.fn()) {
  render(
    <PolicyTable
      policies={[policy]}
      filteredPolicies={[policy]}
      loading={false}
      search=""
      setSearch={vi.fn()}
      sortField="premium"
      sortDirection="asc"
      onSort={onSort}
      onLoadPolicies={vi.fn()}
      page={0}
      totalPages={1}
      totalPolicies={1}
      onPageChange={vi.fn()}
      cancellingId={null}
      onCancel={vi.fn()}
      onLoginRequired={vi.fn()}
    />,
  )
  return onSort
}

describe('PolicyTable', () => {
  it('has no id column; the id appears when the row is clicked and disappears on a second click', async () => {
    renderTable()

    expect(screen.queryByRole('columnheader', { name: /^ID/ })).not.toBeInTheDocument()
    expect(screen.queryByText(ID)).not.toBeInTheDocument()

    await userEvent.click(screen.getByText('Anna Schneider'))
    expect(screen.getByText(ID)).toBeInTheDocument()

    await userEvent.click(screen.getByText('Anna Schneider'))
    expect(screen.queryByText(ID)).not.toBeInTheDocument()
  })

  it('shows customer, product, term, cover, premium and claim types', () => {
    renderTable()

    expect(screen.getByText('Privat-Komfortschutz')).toBeInTheDocument()
    expect(screen.getByText('bis 18.05.2027')).toBeInTheDocument()
    expect(screen.getByText('49,90 €')).toBeInTheDocument()
    expect(screen.getByText('Kfz')).toBeInTheDocument()
    expect(screen.getByText('Aktiv')).toBeInTheDocument()
  })

  it('sorts by premium from the column header', async () => {
    const onSort = renderTable()

    await userEvent.click(screen.getByRole('button', { name: /Prämie/ }))

    expect(onSort).toHaveBeenCalledWith('premium')
  })
})
