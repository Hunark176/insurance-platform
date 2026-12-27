import type { ClaimType } from '@/types/claim'

export const CLAIM_TYPE_LABELS: Record<ClaimType, string> = {
  AUTO: 'Kfz',
  HOME: 'Hausrat / Wohngebäude',
  LIABILITY: 'Haftpflicht',
  LIFE: 'Leben',
}

/** Declaration order of the backend enum. */
export const ALL_CLAIM_TYPES: ClaimType[] = ['AUTO', 'HOME', 'LIFE', 'LIABILITY']

export function claimTypeLabel(type: string): string {
  return CLAIM_TYPE_LABELS[type as ClaimType] ?? type
}
