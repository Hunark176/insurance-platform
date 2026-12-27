import { useCallback, useMemo, useState } from 'react'
import { Plus, Search, Users } from 'lucide-react'
import { fetchCustomers } from '@/api/customerService'
import { Badge } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { Pagination } from '@/components/ui/Pagination'
import { Spinner } from '@/components/ui/Spinner'
import { inputClass, primaryButtonClass, tableHeadClass } from '@/components/ui/forms'
import { countLabel } from '@/utils/formatters'
import { useRemoteData } from '@/hooks/useRemoteData'
import { CreateCustomerDialog } from './CreateCustomerDialog'

const PAGE_SIZE = 25

export function CustomersView() {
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
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {rows.map((customer) => (
                  <tr key={customer.id} className="transition-colors hover:bg-gray-50">
                    <td className="whitespace-nowrap px-4 py-3 font-mono text-xs text-gray-700">
                      {customer.customerNumber}
                    </td>
                    <td className="px-4 py-3 font-medium text-gray-900">{customer.displayName}</td>
                    <td className="px-4 py-3 text-gray-600">{customer.email}</td>
                    <td className="px-4 py-3">
                      <Badge tone={customer.active ? 'green' : 'gray'}>
                        {customer.active ? 'Aktiv' : 'Inaktiv'}
                      </Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <Pagination page={page} totalPages={data?.totalPages ?? 0} onPageChange={setPage} />
      </Card>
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
