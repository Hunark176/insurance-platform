import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Policy } from '@/types/policy'
import { PolicyTable } from './PolicyTable'

const policy: Policy = {
  id: '00000000-0000-7000-8000-000000000001',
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
  annualAggregateLimit: 200000,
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
      sortField="id"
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
  it('shows customer, product, term, cover, premium and claim types without a scrolling table', () => {
    renderTable()

    expect(document.querySelector('table')).toBeNull()
    expect(document.querySelector('.overflow-x-auto')).toBeNull()
    expect(screen.getByText('Anna Schneider')).toBeInTheDocument()
    expect(screen.getByText('Privat-Komfortschutz')).toBeInTheDocument()
    expect(screen.getByText('bis 18.05.2027')).toBeInTheDocument()
    expect(screen.getByText(/Prämie 49,90/)).toBeInTheDocument()
    expect(screen.getByText(/Jahreslimit 200\.000,00/)).toBeInTheDocument()
    expect(screen.getByText('Kfz')).toBeInTheDocument()
    expect(screen.getByText('Hausrat / Wohngebäude')).toBeInTheDocument()
    expect(screen.getByText('Aktiv')).toBeInTheDocument()
  })

  it('sorts by premium through the sort bar', async () => {
    const onSort = renderTable()

    await userEvent.click(screen.getByRole('button', { name: 'Prämie' }))

    expect(onSort).toHaveBeenCalledWith('premium')
  })
})
