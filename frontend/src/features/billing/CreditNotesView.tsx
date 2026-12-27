import { useCallback, useState } from 'react'
import { ReceiptText, Users, Wallet } from 'lucide-react'
import { fetchAllPages } from '@/api/fetchAll'
import { fetchCreditNotes } from '@/api/billingService'
import { fetchPolicies } from '@/api/policyService'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { Pagination } from '@/components/ui/Pagination'
import { Spinner } from '@/components/ui/Spinner'
import { StatCard } from '@/components/ui/StatCard'
import { secondaryButtonClass, tableHeadClass } from '@/components/ui/forms'
import { useRemoteData } from '@/hooks/useRemoteData'
import type { CreditNotePage } from '@/types/billing'
import type { Policy } from '@/types/policy'
import { countLabel, formatCurrency, formatDate, formatDateTime } from '@/utils/formatters'
import { shortId } from '@/utils/ids'

const PAGE_SIZE = 25

interface CreditNotesData {
  notes: CreditNotePage
  policies: Map<string, Policy>
}

export function CreditNotesView() {
  const [page, setPage] = useState(0)
  // The credit notes only carry ids; the policies (public) supply customer, product and cancellation date.
  const load = useCallback(async (): Promise<CreditNotesData> => {
    const [notes, policies] = await Promise.all([
      fetchCreditNotes(page, PAGE_SIZE),
      fetchAllPages((index) => fetchPolicies(index, 100), 10),
    ])
    return { notes, policies: new Map(policies.map((policy) => [policy.id, policy])) }
  }, [page])
  const { data, loading, error } = useRemoteData(load)

  const notes = data?.notes
  const pageTotal = notes?.content.reduce((sum, note) => sum + note.amount, 0) ?? 0
  const customers = new Set(notes?.content.map((note) => note.customerId)).size

  return (
    <div>
      <PageHeader
        title="Gutschriften"
        description="Anteilige Prämienrückerstattung, wenn eine Police vor Ablauf storniert wird"
      />
      {error && <Notice tone="error">{error}</Notice>}
      {notes && notes.content.length > 0 && (
        <div className="mb-6 grid grid-cols-1 gap-4 md:grid-cols-3">
          <StatCard
            label="Gutschriften"
            value={notes.totalElements}
            icon={ReceiptText}
            tone="indigo"
          />
          <StatCard label="Betroffene Kunden" value={customers} icon={Users} tone="blue" />
          <StatCard
            label="Summe auf dieser Seite"
            value={formatCurrency(pageTotal)}
            icon={Wallet}
            tone="green"
          />
        </div>
      )}
      <Card
        title="Gutschriften"
        description={
          notes
            ? `${countLabel(notes.totalElements, 'Gutschrift', 'Gutschriften')} insgesamt`
            : undefined
        }
      >
        {loading && !data && <Spinner />}
        {notes && notes.content.length === 0 && (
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
        {data && notes && notes.content.length > 0 && (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50">
                <tr>
                  <th className={tableHeadClass}>Kunde</th>
                  <th className={tableHeadClass}>Versicherung</th>
                  <th className={tableHeadClass}>Storniert zum</th>
                  <th className={tableHeadClass}>Gutgeschriebene Tage</th>
                  <th className={tableHeadClass}>Erstellt</th>
                  <th className={`${tableHeadClass} text-right`}>Betrag</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {notes.content.map((note) => {
                  const policy = data.policies.get(note.policyId)
                  return (
                    <tr key={note.id} className="transition-colors hover:bg-gray-50">
                      <td className="px-4 py-3">
                        {policy ? (
                          <>
                            <div className="whitespace-nowrap font-medium text-gray-900">
                              {policy.customerName}
                            </div>
                            <div className="text-xs text-gray-500">{policy.customerNumber}</div>
                          </>
                        ) : (
                          <span className="text-gray-500">Kunde #{shortId(note.customerId)}</span>
                        )}
                      </td>
                      <td className="px-4 py-3 text-gray-700">
                        {policy?.productName ?? '–'}
                        <div className="text-xs text-gray-500">
                          Police #{shortId(note.policyId)}
                        </div>
                      </td>
                      <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                        {policy?.cancelledOn ? formatDate(policy.cancelledOn) : '–'}
                      </td>
                      <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                        {note.creditedDays} von {note.termDays} Tagen
                      </td>
                      <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                        {formatDateTime(note.createdAt)}
                      </td>
                      <td className="whitespace-nowrap px-4 py-3 text-right font-semibold text-gray-900">
                        {formatCurrency(note.amount)}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
        <Pagination page={page} totalPages={notes?.totalPages ?? 0} onPageChange={setPage} />
      </Card>
    </div>
  )
}
