import { describe, expect, it } from 'vitest'
import type { Payout } from '@/types/billing'
import type { Claim } from '@/types/claim'
import type { Policy } from '@/types/policy'
import { summarize } from './summary'

function claim(
  id: string,
  status: Claim['status'],
  amount: number,
  createdAt: string,
  type = 'AUTO',
) {
  return { id, status, amount, createdAt, claimType: type } as Claim
}

describe('summarize', () => {
  const claims = [
    claim('1', 'RECEIVED', 100, '2026-01-01T10:00:00Z'),
    claim('2', 'IN_REVIEW', 200, '2026-01-02T10:00:00Z', 'HOME'),
    claim('3', 'APPROVED', 400, '2026-01-03T10:00:00Z'),
    claim('4', 'REJECTED', 800, '2026-01-04T10:00:00Z'),
  ]
  const policies = [{ status: 'ACTIVE' }, { status: 'CANCELLED' }, { status: 'ACTIVE' }] as Policy[]
  const payouts = [
    { status: 'CREATED', amount: 400 },
    { status: 'EXECUTED', amount: 50 },
  ] as Payout[]

  it('counts open and approved claims with their amounts', () => {
    const summary = summarize(claims, policies, payouts)

    expect(summary.totalClaims).toBe(4)
    expect(summary.openClaims).toBe(2)
    expect(summary.openClaimsAmount).toBe(300)
    expect(summary.approvedClaims).toBe(1)
    expect(summary.approvedClaimsAmount).toBe(400)
    expect(summary.byStatus).toEqual({ RECEIVED: 1, IN_REVIEW: 1, APPROVED: 1, REJECTED: 1 })
    expect(summary.byType).toEqual({ AUTO: 3, HOME: 1 })
  })

  it('counts active policies and payouts that still have to be executed', () => {
    const summary = summarize(claims, policies, payouts)

    expect(summary.totalPolicies).toBe(3)
    expect(summary.activePolicies).toBe(2)
    expect(summary.pendingPayouts).toBe(1)
    expect(summary.pendingPayoutsAmount).toBe(400)
  })

  it('lists the newest claims first and at most five', () => {
    const many = Array.from({ length: 7 }, (_, index) =>
      claim(String(index), 'RECEIVED', 1, `2026-02-0${index + 1}T00:00:00Z`),
    )

    const recent = summarize(many, [], []).recentClaims

    expect(recent.map((entry) => entry.id)).toEqual(['6', '5', '4', '3', '2'])
  })

  it('handles empty data', () => {
    const summary = summarize([], [], [])

    expect(summary.totalClaims).toBe(0)
    expect(summary.recentClaims).toEqual([])
  })
})
