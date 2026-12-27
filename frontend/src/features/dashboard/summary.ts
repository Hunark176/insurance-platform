import type { Payout } from '@/types/billing'
import type { Claim, ClaimStatus } from '@/types/claim'
import type { Policy } from '@/types/policy'

export interface DashboardSummary {
  totalPolicies: number
  activePolicies: number
  totalClaims: number
  openClaims: number
  openClaimsAmount: number
  approvedClaims: number
  approvedClaimsAmount: number
  pendingPayouts: number
  pendingPayoutsAmount: number
  byStatus: Record<ClaimStatus, number>
  byType: Record<string, number>
  recentClaims: Claim[]
}

const sum = (values: number[]) => values.reduce((total, value) => total + value, 0)

/** Derives the dashboard figures from the loaded lists. */
export function summarize(
  claims: Claim[],
  policies: Policy[],
  payouts: Payout[],
): DashboardSummary {
  const byStatus: Record<ClaimStatus, number> = {
    RECEIVED: 0,
    IN_REVIEW: 0,
    APPROVED: 0,
    REJECTED: 0,
  }
  const byType: Record<string, number> = {}
  for (const claim of claims) {
    byStatus[claim.status] += 1
    byType[claim.claimType] = (byType[claim.claimType] ?? 0) + 1
  }
  const open = claims.filter((claim) => claim.status === 'RECEIVED' || claim.status === 'IN_REVIEW')
  const approved = claims.filter((claim) => claim.status === 'APPROVED')
  const pending = payouts.filter((payout) => payout.status === 'CREATED')
  return {
    totalPolicies: policies.length,
    activePolicies: policies.filter((policy) => policy.status === 'ACTIVE').length,
    totalClaims: claims.length,
    openClaims: open.length,
    openClaimsAmount: sum(open.map((claim) => claim.amount)),
    approvedClaims: approved.length,
    approvedClaimsAmount: sum(approved.map((claim) => claim.amount)),
    pendingPayouts: pending.length,
    pendingPayoutsAmount: sum(pending.map((payout) => payout.amount)),
    byStatus,
    byType,
    recentClaims: [...claims]
      .sort((left, right) => right.createdAt.localeCompare(left.createdAt))
      .slice(0, 5),
  }
}
