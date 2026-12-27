import { useCallback, useState } from 'react'
import { ReceiptText } from 'lucide-react'
import { fetchCreditNotes } from '@/api/billingService'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { Pagination } from '@/components/ui/Pagination'
import { Spinner } from '@/components/ui/Spinner'
import { secondaryButtonClass, tableHeadClass } from '@/components/ui/forms'
import { useRemoteData } from '@/hooks/useRemoteData'
import { countLabel, formatCurrency, formatDateTime } from '@/utils/formatters'
import { shortId } from '@/utils/ids'

const PAGE_SIZE = 25

export function CreditNotesView() {
  const [page, setPage] = useState(0)
  const load = useCallback(() => fetchCreditNotes(page, PAGE_SIZE), [page])
  const { data, loading, error } = useRemoteData(load)

  return (
    <div>
      <PageHeader
        title="Gutschriften"
        description="Anteilige Prämienrückerstattung, wenn eine Police vor Ablauf storniert wird"
      />
      {error && <Notice tone="error">{error}</Notice>}
      <Card
        title="Gutschriften"
        description={
          data
            ? `${countLabel(data.totalElements, 'Gutschrift', 'Gutschriften')} insgesamt`
            : undefined
        }
      >
        {loading && !data && <Spinner />}
        {data && data.content.length === 0 && (
          <EmptyState
            icon={ReceiptText}
            title="Noch keine Gutschriften"
            description="Eine Gutschrift entsteht, sobald eine Police zu einem Datum vor Laufzeitende storniert wird."
            action={
              <a href="#/policies" className={secondaryButtonClass}>
                Zu den Policen
              </a>
            }
          />
        )}
        {data && data.content.length > 0 && (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50">
                <tr>
                  <th className={tableHeadClass}>Gutschrift</th>
                  <th className={tableHeadClass}>Police</th>
                  <th className={tableHeadClass}>Erstellt</th>
                  <th className={tableHeadClass}>Gutgeschriebene Tage</th>
                  <th className={`${tableHeadClass} text-right`}>Betrag</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {data.content.map((note) => (
                  <tr key={note.id} className="transition-colors hover:bg-gray-50">
                    <td className="whitespace-nowrap px-4 py-3 font-semibold text-gray-900">
                      <span title={note.id}>#{shortId(note.id)}</span>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      #{shortId(note.policyId)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      {formatDateTime(note.createdAt)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      {note.creditedDays} von {note.termDays} Tagen
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right font-semibold text-gray-900">
                      {formatCurrency(note.amount)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <Pagination page={page} totalPages={data?.totalPages ?? 0} onPageChange={setPage} />
      </Card>
    </div>
  )
}
