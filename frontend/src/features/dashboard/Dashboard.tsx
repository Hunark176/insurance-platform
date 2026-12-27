import { useCallback } from 'react'
import { Banknote, FileText, ShieldCheck, Wallet } from 'lucide-react'
import { fetchAllPages } from '@/api/fetchAll'
import { fetchPayouts } from '@/api/billingService'
import { fetchClaims } from '@/api/claimService'
import { fetchPolicies } from '@/api/policyService'
import type { ViewId } from '@/app/navigation'
import { Card } from '@/components/ui/Card'
import { Notice } from '@/components/ui/Notice'
import { HeroBanner } from '@/components/brand/HeroBanner'
import { PageHeader } from '@/components/ui/PageHeader'
import { Spinner } from '@/components/ui/Spinner'
import { StatCard } from '@/components/ui/StatCard'
import { secondaryButtonClass } from '@/components/ui/forms'
import { useRemoteData } from '@/hooks/useRemoteData'
import { ALL_CLAIM_TYPES, claimTypeLabel } from '@/features/claims/claimTypes'
import { CLAIM_STATUS_LABELS, CLAIM_STATUS_STYLES } from '@/features/claims/claimStatus'
import type { Claim, ClaimStatus } from '@/types/claim'
import { formatCurrency, formatDate } from '@/utils/formatters'
import { shortId } from '@/utils/ids'
import { summarize } from './summary'

interface DashboardProps {
  onNavigate: (view: ViewId) => void
}

const STATUS_ORDER: ClaimStatus[] = ['RECEIVED', 'IN_REVIEW', 'APPROVED', 'REJECTED']
const STATUS_BAR: Record<ClaimStatus, string> = {
  RECEIVED: 'bg-gray-400',
  IN_REVIEW: 'bg-amber-400',
  APPROVED: 'bg-green-500',
  REJECTED: 'bg-red-400',
}

function Bar({
  label,
  count,
  max,
  color,
}: {
  label: string
  count: number
  max: number
  color: string
}) {
  return (
    <li>
      <div className="mb-1 flex justify-between text-sm">
        <span className="text-gray-700">{label}</span>
        <span className="font-semibold text-gray-900">{count}</span>
      </div>
      <div className="h-2 overflow-hidden rounded-full bg-gray-100">
        <div
          className={`h-full rounded-full ${color}`}
          style={{ width: max === 0 ? '0%' : `${(count / max) * 100}%` }}
        />
      </div>
    </li>
  )
}

export function Dashboard({ onNavigate }: DashboardProps) {
  const load = useCallback(async () => {
    const [claims, policies, payouts] = await Promise.all([
      fetchAllPages((page) => fetchClaims(page, 100)),
      fetchAllPages((page) => fetchPolicies(page, 100)),
      fetchAllPages((page) => fetchPayouts(page, 100)),
    ])
    return summarize(claims, policies, payouts)
  }, [])
  const { data: summary, loading, error } = useRemoteData(load)

  return (
    <div>
      <HeroBanner />
      <PageHeader
        title="Übersicht"
        description="Kennzahlen zu Schäden, Policen und Auszahlungen auf einen Blick"
        actions={
          <button
            type="button"
            onClick={() => onNavigate('claims')}
            className={secondaryButtonClass}
          >
            Zu den Schadenfällen
          </button>
        }
      />
      {error && <Notice tone="error">{error}</Notice>}
      {loading && !summary && <Spinner />}
      {summary && (
        <div className="space-y-6">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard
              label="Aktive Policen"
              value={summary.activePolicies}
              hint={`${summary.totalPolicies} Policen insgesamt`}
              icon={ShieldCheck}
              tone="indigo"
            />
            <StatCard
              label="Offene Schäden"
              value={summary.openClaims}
              hint={`${formatCurrency(summary.openClaimsAmount)} beantragt`}
              icon={FileText}
              tone="amber"
            />
            <StatCard
              label="Genehmigte Schäden"
              value={summary.approvedClaims}
              hint={`${formatCurrency(summary.approvedClaimsAmount)} genehmigt`}
              icon={Wallet}
              tone="green"
            />
            <StatCard
              label="Auszahlungen offen"
              value={summary.pendingPayouts}
              hint={`${formatCurrency(summary.pendingPayoutsAmount)} noch auszuzahlen`}
              icon={Banknote}
              tone="blue"
            />
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <Card title="Schäden nach Status" description={`${summary.totalClaims} Schadenfälle`}>
              <ul className="space-y-4 p-6">
                {STATUS_ORDER.map((status) => (
                  <Bar
                    key={status}
                    label={CLAIM_STATUS_LABELS[status]}
                    count={summary.byStatus[status]}
                    max={summary.totalClaims}
                    color={STATUS_BAR[status]}
                  />
                ))}
              </ul>
            </Card>
            <Card title="Schäden nach Sparte" description="Verteilung der gemeldeten Schadenarten">
              <ul className="space-y-4 p-6">
                {ALL_CLAIM_TYPES.map((type) => (
                  <Bar
                    key={type}
                    label={claimTypeLabel(type)}
                    count={summary.byType[type] ?? 0}
                    max={summary.totalClaims}
                    color="bg-indigo-500"
                  />
                ))}
              </ul>
            </Card>
          </div>

          <Card
            title="Neueste Schadenmeldungen"
            actions={
              <button
                type="button"
                onClick={() => onNavigate('claims')}
                className="text-sm font-medium text-indigo-600 hover:text-indigo-800"
              >
                Alle ansehen
              </button>
            }
          >
            <RecentClaims claims={summary.recentClaims} />
          </Card>
        </div>
      )}
    </div>
  )
}

function RecentClaims({ claims }: { claims: Claim[] }) {
  if (claims.length === 0) {
    return <p className="px-6 py-8 text-center text-sm text-gray-500">Noch keine Schadenfälle.</p>
  }
  return (
    <ul className="divide-y divide-gray-100">
      {claims.map((claim) => (
        <li key={claim.id} className="flex flex-wrap items-center justify-between gap-3 px-6 py-3">
          <div>
            <p className="text-sm font-medium text-gray-900">
              #{shortId(claim.id)} · {claim.customerName}
            </p>
            <p className="text-xs text-gray-500">
              {claimTypeLabel(claim.claimType)} · {formatDate(claim.occurredOn)}
            </p>
          </div>
          <div className="flex items-center gap-3">
            <span className="text-sm font-semibold text-gray-900">
              {formatCurrency(claim.amount)}
            </span>
            <span
              className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${CLAIM_STATUS_STYLES[claim.status]}`}
            >
              {CLAIM_STATUS_LABELS[claim.status]}
            </span>
          </div>
        </li>
      ))}
    </ul>
  )
}
