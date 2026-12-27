import { useState } from 'react'
import { History, Search, ShieldCheck } from 'lucide-react'
import { Badge, type BadgeTone } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Pagination } from '@/components/ui/Pagination'
import { SortBar } from '@/components/ui/SortBar'
import { Spinner } from '@/components/ui/Spinner'
import { inputClass, primaryButtonClass } from '@/components/ui/forms'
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

// Wide screens: one grid row per policy whose columns share the available width, so nothing
// scrolls sideways. Narrower screens: the same cells wrap into a compact card.
const GRID = 'xl:grid-cols-[6.25rem_minmax(0,1.6fr)_6.5rem_minmax(0,1fr)_5.5rem_9rem]'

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
        <>
          <SortBar
            options={[
              { field: 'id', label: 'ID' },
              { field: 'premium', label: 'Prämie' },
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
            <span>Kunde / Versicherung</span>
            <span>Laufzeit</span>
            <span>Deckung / Prämie</span>
            <span>Status</span>
            <span className="text-right">Aktion</span>
          </div>
          <ul className="divide-y divide-gray-100 border-t border-gray-100 xl:border-t-0">
            {filteredPolicies.map((policy) => (
              <li
                key={policy.id}
                className={`grid grid-cols-2 items-center gap-x-4 gap-y-3 px-6 py-4 transition-colors hover:bg-gray-50 md:grid-cols-[6rem_minmax(0,1fr)_minmax(0,1fr)_9rem] ${GRID}`}
              >
                <span
                  className="order-1 font-semibold text-gray-900 xl:order-none"
                  title={policy.id}
                >
                  #{shortId(policy.id)}
                </span>
                <div className="order-3 col-span-2 min-w-0 md:order-2 xl:order-none xl:col-span-1">
                  <p className="truncate font-medium text-gray-900">{policy.customerName}</p>
                  <p className="truncate text-xs text-gray-500">{policy.customerNumber}</p>
                  <p className="text-xs text-gray-700">{policy.productName}</p>
                </div>
                <div className="order-4 text-sm text-gray-700 md:order-4 md:col-span-2 xl:order-none xl:col-span-1">
                  <p>{formatDate(policy.validFrom)}</p>
                  <p className="text-xs text-gray-500">bis {formatDate(policy.validTo)}</p>
                </div>
                <div className="order-5 min-w-0 justify-self-end text-right md:order-5 xl:order-none xl:justify-self-start xl:text-left">
                  <p className="text-sm font-semibold text-gray-900">
                    {formatCurrency(policy.coverageLimit)}
                  </p>
                  <p className="text-xs text-gray-500">Prämie {formatCurrency(policy.premium)}</p>
                  {policy.annualAggregateLimit !== null && (
                    <p className="text-xs text-gray-500">
                      Jahreslimit {formatCurrency(policy.annualAggregateLimit)}
                    </p>
                  )}
                  <div className="mt-1 flex flex-wrap justify-end gap-1 xl:justify-start">
                    {policy.claimTypes.map((type) => (
                      <Badge key={type} tone="indigo" title={type}>
                        {claimTypeLabel(type)}
                      </Badge>
                    ))}
                  </div>
                </div>
                <span className="order-2 justify-self-end md:order-3 md:justify-self-end xl:order-none xl:justify-self-start">
                  <Badge tone={STATUS[policy.status].tone}>{STATUS[policy.status].label}</Badge>
                </span>
                <div className="order-6 col-span-2 flex items-center justify-end gap-2 md:order-6 md:col-span-1 xl:order-none xl:col-span-1">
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
              </li>
            ))}
          </ul>
          {filteredPolicies.length === 0 && (
            <div className="px-6 py-12 text-center text-sm text-gray-500">
              Keine Policen für diese Suche gefunden.
            </div>
          )}
        </>
      )}

      {!loading && <Pagination page={page} totalPages={totalPages} onPageChange={onPageChange} />}
      <AuditHistoryDialog entity={history} onClose={() => setHistory(null)} />
    </Card>
  )
}
