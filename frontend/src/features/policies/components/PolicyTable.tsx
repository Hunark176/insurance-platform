import { Fragment, useState } from 'react'
import {
  ArrowDown,
  ArrowUp,
  ArrowUpDown,
  ChevronRight,
  History,
  Search,
  ShieldCheck,
} from 'lucide-react'
import { Badge, type BadgeTone } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Pagination } from '@/components/ui/Pagination'
import { IdDetailRow } from '@/components/ui/IdDetailRow'
import { Spinner } from '@/components/ui/Spinner'
import { inputClass, primaryButtonClass, tableHeadClass } from '@/components/ui/forms'
import { AuditHistoryDialog } from '@/features/audit/AuditHistoryDialog'
import { useAuth } from '@/features/auth/useAuth'
import { claimTypeLabel } from '@/features/claims/claimTypes'
import { formatCurrency, formatDate } from '@/utils/formatters'
import type { Policy, PolicyStatus } from '@/types/policy'
import { shortId } from '@/utils/ids'
import { PolicyActions } from './PolicyActions'

interface PolicyTableProps {
  policies: Policy[]
  filteredPolicies: Policy[]
  loading: boolean
  search: string
  setSearch: (value: string) => void
  sortField: 'id' | 'premium'
  sortDirection: 'asc' | 'desc'
  onSort: (field: 'id' | 'premium') => void
  onLoadPolicies: () => void
  page: number
  totalPages: number
  totalPolicies: number
  onPageChange: (page: number) => void
  cancellingId: string | null
  onCancel: (id: string, effectiveOn: string) => Promise<boolean>
  onLoginRequired: () => void
}

const STATUS: Record<PolicyStatus, { label: string; tone: BadgeTone }> = {
  ACTIVE: { label: 'Aktiv', tone: 'green' },
  CANCELLED: { label: 'Storniert', tone: 'gray' },
  EXPIRED: { label: 'Abgelaufen', tone: 'gray' },
}

function SortIcon({ active, direction }: { active: boolean; direction: 'asc' | 'desc' }) {
  if (!active) return <ArrowUpDown aria-hidden="true" className="h-3.5 w-3.5" />
  return direction === 'asc' ? (
    <ArrowUp aria-hidden="true" className="h-3.5 w-3.5" />
  ) : (
    <ArrowDown aria-hidden="true" className="h-3.5 w-3.5" />
  )
}

export function PolicyTable({
  policies,
  filteredPolicies,
  loading,
  search,
  setSearch,
  sortField,
  sortDirection,
  onSort,
  onLoadPolicies,
  page,
  totalPages,
  totalPolicies,
  onPageChange,
  cancellingId,
  onCancel,
  onLoginRequired,
}: PolicyTableProps) {
  const { hasAnyRole } = useAuth()
  const [expandedId, setExpandedId] = useState<string | null>(null)
  const [history, setHistory] = useState<{ type: string; id: string; label: string } | null>(null)

  return (
    <Card
      title="Versicherungspolicen"
      description={`${filteredPolicies.length} von ${policies.length} Policen auf dieser Seite · ${totalPolicies} insgesamt`}
      actions={
        <div className="relative w-full sm:w-80">
          <Search
            aria-hidden="true"
            className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400"
          />
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Policen suchen..."
            aria-label="Policen durchsuchen"
            className={`${inputClass} pl-9`}
          />
        </div>
      }
    >
      {policies.length === 0 && !loading && (
        <EmptyState
          icon={ShieldCheck}
          title="Noch keine Policen geladen"
          description="Lade die Versicherungspolicen aus dem Backend, um sie hier anzuzeigen."
          action={
            <button type="button" onClick={onLoadPolicies} className={primaryButtonClass}>
              Policen laden
            </button>
          }
        />
      )}

      {loading && <Spinner label="Policen werden geladen..." />}

      {policies.length > 0 && !loading && (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-gray-50">
              <tr>
                <th className={tableHeadClass}>Kunde / Versicherung</th>
                <th className={tableHeadClass}>
                  <button
                    type="button"
                    onClick={() => onSort('premium')}
                    className="flex items-center gap-1.5 uppercase tracking-wider hover:text-gray-900"
                  >
                    Prämie
                    <SortIcon active={sortField === 'premium'} direction={sortDirection} />
                  </button>
                </th>
                <th className={tableHeadClass}>Laufzeit</th>
                <th className={tableHeadClass}>Deckung</th>
                <th className={tableHeadClass}>Status</th>
                <th className={`${tableHeadClass} text-right`}>Aktion</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filteredPolicies.map((policy) => (
                <Fragment key={policy.id}>
                  <tr
                    onClick={(event) => {
                      if ((event.target as HTMLElement).closest('button, a, input, select')) return
                      setExpandedId(expandedId === policy.id ? null : policy.id)
                    }}
                    className="cursor-pointer transition-colors hover:bg-gray-50"
                  >
                    <td className="px-4 py-3 text-gray-700">
                      <div className="flex items-start gap-2">
                        <button
                          type="button"
                          aria-expanded={expandedId === policy.id}
                          aria-label={`ID von Police #${shortId(policy.id)} anzeigen`}
                          title="ID anzeigen"
                          onClick={() => setExpandedId(expandedId === policy.id ? null : policy.id)}
                          className="mt-0.5 rounded p-0.5 text-gray-400 hover:bg-gray-100 hover:text-gray-700"
                        >
                          <ChevronRight
                            aria-hidden="true"
                            className={`h-4 w-4 transition-transform ${expandedId === policy.id ? 'rotate-90' : ''}`}
                          />
                        </button>
                        <div>
                          <div className="whitespace-nowrap font-medium text-gray-900">
                            {policy.customerName}
                          </div>
                          <div className="text-xs text-gray-500">{policy.customerNumber}</div>
                          <div className="mt-1 text-sm">{policy.productName}</div>
                        </div>
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      {formatCurrency(policy.premium)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      <div>{formatDate(policy.validFrom)}</div>
                      <div className="text-xs text-gray-500">bis {formatDate(policy.validTo)}</div>
                    </td>
                    <td className="px-4 py-3 text-gray-700">
                      <div className="whitespace-nowrap">
                        {formatCurrency(policy.coverageLimit)}
                      </div>
                      {policy.annualAggregateLimit !== null && (
                        <div className="whitespace-nowrap text-xs text-gray-500">
                          Jahreslimit {formatCurrency(policy.annualAggregateLimit)}
                        </div>
                      )}
                      <div className="mt-1 flex flex-wrap gap-1">
                        {policy.claimTypes.map((type) => (
                          <Badge key={type} tone="indigo" title={type}>
                            {claimTypeLabel(type)}
                          </Badge>
                        ))}
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3">
                      <Badge tone={STATUS[policy.status].tone}>{STATUS[policy.status].label}</Badge>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      <div className="flex items-center justify-end gap-2">
                        <PolicyActions
                          policy={policy}
                          cancelling={cancellingId === policy.id}
                          onCancel={onCancel}
                          onLoginRequired={onLoginRequired}
                        />
                        {hasAnyRole('ADMIN') && (
                          <button
                            type="button"
                            onClick={() =>
                              setHistory({
                                type: 'POLICY',
                                id: policy.id,
                                label: `Police #${shortId(policy.id)}`,
                              })
                            }
                            aria-label={`Verlauf von Police #${shortId(policy.id)}`}
                            title="Verlauf anzeigen"
                            className="rounded-lg p-1.5 text-gray-400 transition hover:bg-gray-100 hover:text-gray-700"
                          >
                            <History aria-hidden="true" className="h-4 w-4" />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                  {expandedId === policy.id && (
                    <IdDetailRow colSpan={6} label="Policen-ID" id={policy.id} />
                  )}
                </Fragment>
              ))}
            </tbody>
          </table>
          {filteredPolicies.length === 0 && (
            <div className="px-6 py-12 text-center text-sm text-gray-500">
              Keine Policen für diese Suche gefunden.
            </div>
          )}
        </div>
      )}

      {!loading && <Pagination page={page} totalPages={totalPages} onPageChange={onPageChange} />}
      <AuditHistoryDialog entity={history} onClose={() => setHistory(null)} />
    </Card>
  )
}
