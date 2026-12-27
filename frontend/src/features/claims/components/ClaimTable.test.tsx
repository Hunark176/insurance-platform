import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { authStore, toBasicToken } from '@/features/auth/authStore'
import type { Claim } from '@/types/claim'
import { ClaimTable } from './ClaimTable'

const claim = {
  id: '00000000-0000-7000-8000-000000000002',
  customerName: 'Anna Schneider',
  customerNumber: 'DEMO-1001',
  claimType: 'LIABILITY',
  occurredOn: '2026-12-07',
  amount: 850,
  status: 'IN_REVIEW',
} as Claim

function renderTable(overrides: Partial<Parameters<typeof ClaimTable>[0]> = {}) {
  const onSort = vi.fn()
  render(
    <ClaimTable
      claims={[claim]}
      filteredClaims={[claim]}
      loading={false}
      search=""
      setSearch={vi.fn()}
      sortField="id"
      sortDirection="asc"
      onSort={onSort}
      onLoadClaims={vi.fn()}
      page={0}
      totalPages={1}
      totalClaims={1}
      onPageChange={vi.fn()}
      updatingId={null}
      onStatusChange={vi.fn()}
      onLoginRequired={vi.fn()}
      {...overrides}
    />,
  )
  return { onSort }
}

describe('ClaimTable', () => {
  afterEach(() => authStore.setSession(null))

  it('lists claims as rows that fit the width instead of a scrolling table', () => {
    renderTable()

    expect(document.querySelector('table')).toBeNull()
    expect(document.querySelector('.overflow-x-auto')).toBeNull()
    expect(screen.getByText('#00000002')).toBeInTheDocument()
    expect(screen.getByText('Anna Schneider')).toBeInTheDocument()
    expect(screen.getByText('Haftpflicht')).toBeInTheDocument()
    expect(screen.getByText('In Prüfung')).toBeInTheDocument()
  })

  it('sorts through the sort bar and marks the active field', async () => {
    const { onSort } = renderTable({ sortField: 'amount', sortDirection: 'desc' })

    expect(screen.getByRole('button', { name: 'Betrag' })).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByRole('button', { name: 'ID' })).toHaveAttribute('aria-pressed', 'false')

    await userEvent.click(screen.getByRole('button', { name: 'ID' }))

    expect(onSort).toHaveBeenCalledWith('id')
  })

  it('offers the history only to administrators', () => {
    renderTable()
    expect(screen.queryByRole('button', { name: /Verlauf von Schaden/ })).not.toBeInTheDocument()
  })

  it('shows the history button for an administrator', () => {
    authStore.setSession({
      username: 'admin',
      roles: ['ADMIN'],
      token: toBasicToken('a', 'a'),
      customerNumber: null,
    })
    renderTable()

    expect(
      screen.getByRole('button', { name: 'Verlauf von Schaden #00000002' }),
    ).toBeInTheDocument()
  })

  it('says so when the search finds nothing', () => {
    renderTable({ filteredClaims: [] })

    expect(screen.getByText('Keine Claims gefunden')).toBeInTheDocument()
  })
})
