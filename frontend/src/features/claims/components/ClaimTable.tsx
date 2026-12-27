import { Fragment, useState } from 'react'
import {
  ArrowDown,
  ArrowUp,
  ArrowUpDown,
  ChevronRight,
  FileText,
  History,
  Search,
} from 'lucide-react'
import { Badge } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Pagination } from '@/components/ui/Pagination'
import { IdDetailRow } from '@/components/ui/IdDetailRow'
import { Spinner } from '@/components/ui/Spinner'
import { inputClass, primaryButtonClass, tableHeadClass } from '@/components/ui/forms'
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

function SortIcon({ active, direction }: { active: boolean; direction: 'asc' | 'desc' }) {
  if (!active) return <ArrowUpDown aria-hidden="true" className="h-3.5 w-3.5" />
  return direction === 'asc' ? (
    <ArrowUp aria-hidden="true" className="h-3.5 w-3.5" />
  ) : (
    <ArrowDown aria-hidden="true" className="h-3.5 w-3.5" />
  )
}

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
  const [expandedId, setExpandedId] = useState<string | null>(null)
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
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-gray-50">
              <tr>
                <th className={tableHeadClass}>Kunde</th>
                <th className={tableHeadClass}>Claim-Typ</th>
                <th className={tableHeadClass}>Schadendatum</th>
                <th className={`${tableHeadClass} text-right`}>
                  <button
                    type="button"
                    onClick={() => onSort('amount')}
                    className="ml-auto flex items-center gap-1.5 uppercase tracking-wider hover:text-gray-900"
                  >
                    Betrag
                    <SortIcon active={sortField === 'amount'} direction={sortDirection} />
                  </button>
                </th>
                <th className={tableHeadClass}>Status</th>
                <th className={`${tableHeadClass} text-right`}>Aktion</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filteredClaims.map((claim) => (
                <Fragment key={claim.id}>
                  <tr
                    onClick={(event) => {
                      if ((event.target as HTMLElement).closest('button, a, input, select')) return
                      setExpandedId(expandedId === claim.id ? null : claim.id)
                    }}
                    className="group cursor-pointer transition-colors hover:bg-gray-50"
                  >
                    <td className="px-4 py-3">
                      <div className="flex items-start gap-2">
                        <button
                          type="button"
                          aria-expanded={expandedId === claim.id}
                          aria-label={`ID von Schaden #${shortId(claim.id)} anzeigen`}
                          title="ID anzeigen"
                          onClick={() => setExpandedId(expandedId === claim.id ? null : claim.id)}
                          className="mt-0.5 rounded p-0.5 text-gray-400 hover:bg-gray-100 hover:text-gray-700"
                        >
                          <ChevronRight
                            aria-hidden="true"
                            className={`h-4 w-4 transition-transform ${expandedId === claim.id ? 'rotate-90' : ''}`}
                          />
                        </button>
                        <div>
                          <div className="whitespace-nowrap font-medium text-gray-900">
                            {claim.customerName}
                          </div>
                          <div className="text-xs text-gray-500">{claim.customerNumber}</div>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone="indigo" title={claim.claimType}>
                        {claimTypeLabel(claim.claimType)}
                      </Badge>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      {formatDate(claim.occurredOn)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right font-semibold text-gray-900">
                      {formatCurrency(claim.amount)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3">
                      <span
                        className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${CLAIM_STATUS_STYLES[claim.status] ?? ''}`}
                      >
                        {CLAIM_STATUS_LABELS[claim.status] ?? claim.status}
                      </span>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      <div className="flex items-center justify-end gap-2">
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
                    </td>
                  </tr>
                  {expandedId === claim.id && (
                    <IdDetailRow colSpan={6} label="Schaden-ID" id={claim.id} />
                  )}
                </Fragment>
              ))}
            </tbody>
          </table>

          {filteredClaims.length === 0 && (
            <div className="px-6 py-12 text-center">
              <p className="text-sm font-medium text-gray-700">Keine Claims gefunden</p>
              <p className="mt-1 text-sm text-gray-500">Ändere deinen Suchbegriff.</p>
            </div>
          )}
        </div>
      )}

      {totalClaims > 0 && !loading && (
        <p className="border-t border-gray-100 bg-gray-50 px-4 py-3 text-sm text-gray-500">
          Sortiert nach{' '}
          <strong className="font-medium text-gray-700">
            {sortField === 'id' ? 'ID' : 'Betrag'}
          </strong>{' '}
          ({sortDirection === 'asc' ? 'aufsteigend' : 'absteigend'})
        </p>
      )}
      {!loading && <Pagination page={page} totalPages={totalPages} onPageChange={onPageChange} />}
      <AuditHistoryDialog entity={history} onClose={() => setHistory(null)} />
    </Card>
  )
}
