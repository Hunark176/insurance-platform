import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { authStore, toBasicToken } from '@/features/auth/authStore'
import type { Claim } from '@/types/claim'
import { ClaimTable } from './ClaimTable'

const ID = '00000000-0000-7000-8000-000000000002'
const claim = {
  id: ID,
  customerName: 'Anna Schneider',
  customerNumber: 'DEMO-1001',
  claimType: 'LIABILITY',
  occurredOn: '2026-12-07',
  amount: 850,
  status: 'IN_REVIEW',
} as Claim

function renderTable(onStatusChange = vi.fn()) {
  const onSort = vi.fn()
  render(
    <ClaimTable
      claims={[claim]}
      filteredClaims={[claim]}
      loading={false}
      search=""
      setSearch={vi.fn()}
      sortField="amount"
      sortDirection="desc"
      onSort={onSort}
      onLoadClaims={vi.fn()}
      page={0}
      totalPages={1}
      totalClaims={1}
      onPageChange={vi.fn()}
      updatingId={null}
      onStatusChange={onStatusChange}
      onLoginRequired={vi.fn()}
    />,
  )
  return { onSort }
}

describe('ClaimTable', () => {
  afterEach(() => authStore.setSession(null))

  it('has no id column; the id stays hidden until the row is clicked', async () => {
    renderTable()

    expect(screen.queryByRole('columnheader', { name: 'ID' })).not.toBeInTheDocument()
    expect(screen.queryByText(ID)).not.toBeInTheDocument()
    expect(screen.queryByText('#00000002')).not.toBeInTheDocument()

    await userEvent.click(screen.getByText('Anna Schneider'))
    expect(screen.getByText(ID)).toBeInTheDocument()

    await userEvent.click(screen.getByText('Anna Schneider'))
    expect(screen.queryByText(ID)).not.toBeInTheDocument()
  })

  it('opens the id with the keyboard-accessible toggle button', async () => {
    renderTable()
    const toggle = screen.getByRole('button', { name: 'ID von Schaden #00000002 anzeigen' })
    expect(toggle).toHaveAttribute('aria-expanded', 'false')

    await userEvent.click(toggle)

    expect(toggle).toHaveAttribute('aria-expanded', 'true')
    expect(screen.getByText(ID)).toBeInTheDocument()
  })

  it('does not open the id when an action button in the row is used', async () => {
    authStore.setSession({
      username: 'clerk',
      roles: ['CLERK'],
      token: toBasicToken('c', 'c'),
      customerNumber: null,
    })
    const onStatusChange = vi.fn()
    renderTable(onStatusChange)

    await userEvent.click(screen.getByRole('button', { name: 'Genehmigen' }))

    expect(onStatusChange).toHaveBeenCalledWith(ID, 'APPROVED')
    expect(screen.queryByText(ID)).not.toBeInTheDocument()
  })

  it('still sorts by amount from the column header', async () => {
    const { onSort } = renderTable()

    await userEvent.click(screen.getByRole('button', { name: /Betrag/ }))

    expect(onSort).toHaveBeenCalledWith('amount')
  })
})
