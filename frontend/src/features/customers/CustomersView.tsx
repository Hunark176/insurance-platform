import { Fragment, useCallback, useMemo, useState } from 'react'
import { ChevronRight, History, Plus, Search, Users } from 'lucide-react'
import { fetchCustomers } from '@/api/customerService'
import { Badge } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { IdDetailRow } from '@/components/ui/IdDetailRow'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { Pagination } from '@/components/ui/Pagination'
import { Spinner } from '@/components/ui/Spinner'
import { inputClass, primaryButtonClass, tableHeadClass } from '@/components/ui/forms'
import { AuditHistoryDialog } from '@/features/audit/AuditHistoryDialog'
import { useAuth } from '@/features/auth/useAuth'
import { countLabel } from '@/utils/formatters'
import { useRemoteData } from '@/hooks/useRemoteData'
import { CreateCustomerDialog } from './CreateCustomerDialog'

const PAGE_SIZE = 25

export function CustomersView() {
  const { hasAnyRole } = useAuth()
  const isAdmin = hasAnyRole('ADMIN')
  const [expandedId, setExpandedId] = useState<string | null>(null)
  const [history, setHistory] = useState<{ type: string; id: string; label: string } | null>(null)
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [created, setCreated] = useState('')
  const load = useCallback(() => fetchCustomers(page, PAGE_SIZE), [page])
  const { data, loading, error, reload } = useRemoteData(load)

  const rows = useMemo(() => {
    const term = search.trim().toLowerCase()
    return (data?.content ?? []).filter(
      (customer) =>
        term === '' ||
        [customer.displayName, customer.customerNumber, customer.email].some((value) =>
          value.toLowerCase().includes(term),
        ),
    )
  }, [data, search])

  return (
    <div>
      <PageHeader
        title="Kunden"
        description="Kundenstamm für Sachbearbeitung und Administration"
        actions={
          <button type="button" className={primaryButtonClass} onClick={() => setCreateOpen(true)}>
            <Plus aria-hidden="true" className="h-4 w-4" />
            Kunde anlegen
          </button>
        }
      />
      {error && <Notice tone="error">{error}</Notice>}
      {created && <Notice tone="success">{created}</Notice>}
      <Card
        title="Kundenstamm"
        description={
          data ? `${countLabel(data.totalElements, 'Kunde', 'Kunden')} insgesamt` : undefined
        }
        actions={
          <div className="relative w-full sm:w-72">
            <Search
              aria-hidden="true"
              className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400"
            />
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Diese Seite durchsuchen…"
              aria-label="Kunden durchsuchen"
              className={`${inputClass} pl-9`}
            />
          </div>
        }
      >
        {loading && !data && <Spinner />}
        {data && rows.length === 0 && (
          <EmptyState
            icon={Users}
            title="Keine Kunden gefunden"
            description={search ? 'Ändere den Suchbegriff.' : 'Lege den ersten Kunden an.'}
          />
        )}
        {rows.length > 0 && (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50">
                <tr>
                  <th className={tableHeadClass}>Kundennummer</th>
                  <th className={tableHeadClass}>Name</th>
                  <th className={tableHeadClass}>E-Mail</th>
                  <th className={tableHeadClass}>Status</th>
                  {isAdmin && <th className={`${tableHeadClass} text-right`}>Aktion</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {rows.map((customer) => {
                  const expanded = expandedId === customer.id
                  const toggle = () => setExpandedId(expanded ? null : customer.id)
                  return (
                    <Fragment key={customer.id}>
                      <tr
                        onClick={(event) => {
                          if ((event.target as HTMLElement).closest('button')) return
                          toggle()
                        }}
                        className="cursor-pointer transition-colors hover:bg-gray-50"
                      >
                        <td className="whitespace-nowrap px-4 py-3 font-mono text-xs text-gray-700">
                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              aria-expanded={expanded}
                              aria-label={`ID von Kunde ${customer.customerNumber} anzeigen`}
                              title="ID anzeigen"
                              onClick={toggle}
                              className="rounded p-0.5 text-gray-400 hover:bg-gray-100 hover:text-gray-700"
                            >
                              <ChevronRight
                                aria-hidden="true"
                                className={`h-4 w-4 transition-transform ${expanded ? 'rotate-90' : ''}`}
                              />
                            </button>
                            {customer.customerNumber}
                          </div>
                        </td>
                        <td className="px-4 py-3 font-medium text-gray-900">
                          {customer.displayName}
                        </td>
                        <td className="px-4 py-3 text-gray-600">{customer.email}</td>
                        <td className="px-4 py-3">
                          <Badge tone={customer.active ? 'green' : 'gray'}>
                            {customer.active ? 'Aktiv' : 'Inaktiv'}
                          </Badge>
                        </td>
                        {isAdmin && (
                          <td className="px-4 py-3 text-right">
                            <button
                              type="button"
                              onClick={() =>
                                setHistory({
                                  type: 'CUSTOMER',
                                  id: customer.id,
                                  label: `${customer.displayName} (${customer.customerNumber})`,
                                })
                              }
                              aria-label={`Verlauf von Kunde ${customer.customerNumber}`}
                              title="Verlauf anzeigen"
                              className="rounded-lg p-1.5 text-gray-400 transition hover:bg-gray-100 hover:text-gray-700"
                            >
                              <History aria-hidden="true" className="h-4 w-4" />
                            </button>
                          </td>
                        )}
                      </tr>
                      {expanded && (
                        <IdDetailRow colSpan={isAdmin ? 5 : 4} label="Kunden-ID" id={customer.id} />
                      )}
                    </Fragment>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
        <Pagination page={page} totalPages={data?.totalPages ?? 0} onPageChange={setPage} />
      </Card>
      <AuditHistoryDialog entity={history} onClose={() => setHistory(null)} />
      <CreateCustomerDialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={(customer) => {
          setCreateOpen(false)
          setCreated(`Kunde ${customer.displayName} (${customer.customerNumber}) wurde angelegt.`)
          reload()
        }}
      />
    </div>
  )
}
