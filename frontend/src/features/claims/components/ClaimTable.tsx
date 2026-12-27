import { useState } from 'react'
import { FileText, History, Search } from 'lucide-react'
import { Badge } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Pagination } from '@/components/ui/Pagination'
import { SortBar } from '@/components/ui/SortBar'
import { Spinner } from '@/components/ui/Spinner'
import { inputClass, primaryButtonClass } from '@/components/ui/forms'
import { AuditHistoryDialog } from '@/features/audit/AuditHistoryDialog'
import { useAuth } from '@/features/auth/useAuth'
import { CLAIM_STATUS_LABELS, CLAIM_STATUS_STYLES } from '@/features/claims/claimStatus'
import { claimTypeLabel } from '@/features/claims/claimTypes'
import type { Claim, ClaimStatus } from '@/types/claim'
import { formatCurrency, formatDate } from '@/utils/formatters'
import { shortId } from '@/utils/ids'
import { ClaimActions } from './ClaimActions'

interface ClaimTableProps {
  claims: Claim[]
  filteredClaims: Claim[]
  loading: boolean
  search: string
  setSearch: (value: string) => void
  sortField: 'id' | 'amount'
  sortDirection: 'asc' | 'desc'
  onSort: (field: 'id' | 'amount') => void
  onLoadClaims: () => void
  page: number
  totalPages: number
  totalClaims: number
  onPageChange: (page: number) => void
  updatingId: string | null
  onStatusChange: (id: string, status: ClaimStatus) => void
  onLoginRequired: () => void
}

// Wide screens: one grid row per claim whose columns share the available width, so nothing
// scrolls sideways. Narrower screens: the same cells wrap into a compact card.
const GRID = 'xl:grid-cols-[6.25rem_minmax(0,1.5fr)_minmax(0,1fr)_6.5rem_7.5rem_15rem]'

export function ClaimTable({
  claims,
  filteredClaims,
  loading,
  search,
  setSearch,
  sortField,
  sortDirection,
  onSort,
  onLoadClaims,
  page,
  totalPages,
  totalClaims,
  onPageChange,
  updatingId,
  onStatusChange,
  onLoginRequired,
}: ClaimTableProps) {
  const { hasAnyRole } = useAuth()
  const [history, setHistory] = useState<{ type: string; id: string; label: string } | null>(null)

  return (
    <Card
      title="Schadenfälle"
      description={`${filteredClaims.length} von ${claims.length} Claims auf dieser Seite · ${totalClaims} insgesamt`}
      actions={
        <div className="relative w-full sm:w-72">
          <Search
            aria-hidden="true"
            className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400"
          />
          <input
            type="text"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Diese Seite durchsuchen..."
            aria-label="Schadenfälle durchsuchen"
            className={`${inputClass} pl-9`}
          />
        </div>
      }
    >
      {claims.length === 0 && !loading && totalClaims === 0 && (
        <EmptyState
          icon={FileText}
          title="Keine Claims geladen"
          description="Für diese Übersicht wurden keine Schadenfälle zurückgegeben."
          action={
            <button type="button" onClick={onLoadClaims} className={primaryButtonClass}>
              Claims laden
            </button>
          }
        />
      )}

      {claims.length === 0 && !loading && totalClaims > 0 && (
        <p className="px-6 py-12 text-center text-sm font-medium text-gray-700">
          Keine Claims auf dieser Seite
        </p>
      )}

      {loading && <Spinner label="Claims werden geladen..." />}

      {claims.length > 0 && !loading && (
        <>
          <SortBar
            options={[
              { field: 'id', label: 'ID' },
              { field: 'amount', label: 'Betrag' },
            ]}
            field={sortField}
            direction={sortDirection}
            onSort={onSort}
          />
          <div
            aria-hidden="true"
            className={`hidden gap-x-4 border-y border-gray-100 bg-gray-50 px-6 py-2.5 text-xs font-semibold uppercase tracking-wider text-gray-500 xl:grid ${GRID}`}
          >
            <span>ID</span>
            <span>Kunde</span>
            <span>Claim-Typ / Datum</span>
            <span className="text-right">Betrag</span>
            <span>Status</span>
            <span className="text-right">Aktion</span>
          </div>
          <ul className="divide-y divide-gray-100 border-t border-gray-100 xl:border-t-0">
            {filteredClaims.map((claim) => (
              <li
                key={claim.id}
                className={`grid grid-cols-2 items-center gap-x-4 gap-y-3 px-6 py-4 transition-colors hover:bg-gray-50 md:grid-cols-[6rem_minmax(0,1fr)_7.5rem_6.5rem] ${GRID}`}
              >
                <span
                  className="order-1 font-semibold text-gray-900 xl:order-none"
                  title={claim.id}
                >
                  #{shortId(claim.id)}
                </span>
                <div className="order-3 col-span-2 min-w-0 md:order-2 md:col-span-1 xl:order-none xl:col-span-1">
                  <p className="truncate font-medium text-gray-900">{claim.customerName}</p>
                  <p className="truncate text-xs text-gray-500">{claim.customerNumber}</p>
                </div>
                <div className="order-4 flex min-w-0 flex-wrap items-center gap-x-2 gap-y-1 md:order-5 md:col-span-2 xl:order-none xl:col-span-1 xl:block">
                  <Badge tone="indigo" title={claim.claimType}>
                    {claimTypeLabel(claim.claimType)}
                  </Badge>
                  <p className="text-xs text-gray-500 xl:mt-1">{formatDate(claim.occurredOn)}</p>
                </div>
                <span className="order-5 justify-self-end font-semibold text-gray-900 md:order-4 xl:order-none">
                  {formatCurrency(claim.amount)}
                </span>
                <span
                  className={`order-2 inline-flex w-fit items-center justify-self-end rounded-full md:order-3 md:justify-self-start px-2.5 py-1 text-xs font-semibold ring-1 ring-inset xl:order-none xl:justify-self-start ${CLAIM_STATUS_STYLES[claim.status] ?? ''}`}
                >
                  {CLAIM_STATUS_LABELS[claim.status] ?? claim.status}
                </span>
                <div className="order-6 col-span-2 flex items-center justify-end gap-2 md:order-6 xl:order-none xl:col-span-1">
                  <ClaimActions
                    claim={claim}
                    updating={updatingId === claim.id}
                    onStatusChange={onStatusChange}
                    onLoginRequired={onLoginRequired}
                  />
                  {hasAnyRole('ADMIN') && (
                    <button
                      type="button"
                      onClick={() =>
                        setHistory({
                          type: 'CLAIM',
                          id: claim.id,
                          label: `Schaden #${shortId(claim.id)}`,
                        })
                      }
                      aria-label={`Verlauf von Schaden #${shortId(claim.id)}`}
                      title="Verlauf anzeigen"
                      className="rounded-lg p-1.5 text-gray-400 transition hover:bg-gray-100 hover:text-gray-700"
                    >
                      <History aria-hidden="true" className="h-4 w-4" />
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>

          {filteredClaims.length === 0 && (
            <div className="px-6 py-12 text-center">
              <p className="text-sm font-medium text-gray-700">Keine Claims gefunden</p>
              <p className="mt-1 text-sm text-gray-500">Ändere deinen Suchbegriff.</p>
            </div>
          )}
        </>
      )}

      {!loading && <Pagination page={page} totalPages={totalPages} onPageChange={onPageChange} />}
      <AuditHistoryDialog entity={history} onClose={() => setHistory(null)} />
    </Card>
  )
}
