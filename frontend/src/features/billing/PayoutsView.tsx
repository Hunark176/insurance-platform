import { useCallback, useState } from 'react'
import { Banknote } from 'lucide-react'
import { executePayout, fetchPayouts } from '@/api/billingService'
import { describeApiError } from '@/api/apiErrors'
import { Badge } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { Pagination } from '@/components/ui/Pagination'
import { Spinner } from '@/components/ui/Spinner'
import { primaryButtonClass, secondaryButtonClass, tableHeadClass } from '@/components/ui/forms'
import { useAuth } from '@/features/auth/useAuth'
import { useRemoteData } from '@/hooks/useRemoteData'
import { countLabel, formatCurrency } from '@/utils/formatters'
import { shortId } from '@/utils/ids'

const PAGE_SIZE = 25

interface PayoutsViewProps {
  onLoginRequired: () => void
}

export function PayoutsView({ onLoginRequired }: PayoutsViewProps) {
  const { session, hasAnyRole } = useAuth()
  const [page, setPage] = useState(0)
  const load = useCallback(() => fetchPayouts(page, PAGE_SIZE), [page])
  const { data, loading, error, reload } = useRemoteData(load)
  const [payingId, setPayingId] = useState<string | null>(null)
  const [notice, setNotice] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)

  const pay = async (id: string) => {
    if (session === null) {
      onLoginRequired()
      return
    }
    setPayingId(id)
    setNotice(null)
    try {
      await executePayout(id)
      setNotice({ tone: 'success', text: `Auszahlung #${shortId(id)} wurde ausgeführt.` })
      reload()
    } catch (failure) {
      setNotice({ tone: 'error', text: describeApiError(failure) })
    } finally {
      setPayingId(null)
    }
  }

  const canPay = hasAnyRole('ADMIN')

  return (
    <div>
      <PageHeader
        title="Auszahlungen"
        description="Für jeden genehmigten Schaden entsteht genau eine Auszahlung; ausführen darf sie nur ein Administrator."
        actions={
          <button
            type="button"
            onClick={reload}
            disabled={loading}
            className={secondaryButtonClass}
          >
            Aktualisieren
          </button>
        }
      />
      {error && <Notice tone="error">{error}</Notice>}
      {notice && <Notice tone={notice.tone}>{notice.text}</Notice>}
      <Card
        title="Auszahlungen"
        description={
          data
            ? `${countLabel(data.totalElements, 'Auszahlung', 'Auszahlungen')} insgesamt`
            : undefined
        }
      >
        {loading && !data && <Spinner />}
        {data && data.content.length === 0 && (
          <EmptyState
            icon={Banknote}
            title="Noch keine Auszahlungen"
            description="Sobald ein Schaden genehmigt wird, erscheint hier die Auszahlung."
          />
        )}
        {data && data.content.length > 0 && (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50">
                <tr>
                  <th className={tableHeadClass}>Auszahlung</th>
                  <th className={tableHeadClass}>Schaden</th>
                  <th className={tableHeadClass}>Police</th>
                  <th className={`${tableHeadClass} text-right`}>Betrag</th>
                  <th className={tableHeadClass}>Status</th>
                  <th className={`${tableHeadClass} text-right`}>Aktion</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {data.content.map((payout) => (
                  <tr key={payout.id} className="transition-colors hover:bg-gray-50">
                    <td className="whitespace-nowrap px-4 py-3 font-semibold text-gray-900">
                      <span title={payout.id}>#{shortId(payout.id)}</span>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      #{shortId(payout.claimId)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-gray-700">
                      #{shortId(payout.policyId)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right font-semibold text-gray-900">
                      {formatCurrency(payout.amount)}
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone={payout.status === 'EXECUTED' ? 'green' : 'amber'}>
                        {payout.status === 'EXECUTED' ? 'Ausgezahlt' : 'Zur Auszahlung bereit'}
                      </Badge>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      {payout.status === 'CREATED' ? (
                        <button
                          type="button"
                          className={primaryButtonClass}
                          disabled={payingId === payout.id || (session !== null && !canPay)}
                          title={
                            session !== null && !canPay
                              ? 'Auszahlungen dürfen nur Administratoren ausführen.'
                              : undefined
                          }
                          onClick={() => void pay(payout.id)}
                        >
                          {payingId === payout.id ? 'Wird ausgezahlt…' : 'Auszahlen'}
                        </button>
                      ) : (
                        <span className="text-xs text-gray-400">–</span>
                      )}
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
