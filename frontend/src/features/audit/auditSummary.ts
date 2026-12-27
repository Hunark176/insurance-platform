import { CLAIM_STATUS_LABELS } from '@/features/claims/claimStatus'
import { formatDate } from '@/utils/formatters'
import { shortId } from '@/utils/ids'

export interface SummaryPart {
  label: string
  value: string
}

const KEY_LABELS: Record<string, string> = {
  from: 'Vorher',
  to: 'Nachher',
  status: 'Status',
  effectiveOn: 'Letzter gedeckter Tag',
  claimId: 'Schaden',
  policyId: 'Police',
  days: 'Gutgeschriebene Tage',
}

const OTHER_STATUS_LABELS: Record<string, string> = {
  ACTIVE: 'Aktiv',
  CANCELLED: 'Storniert',
  EXPIRED: 'Abgelaufen',
  CREATED: 'Zur Auszahlung bereit',
  EXECUTED: 'Ausgezahlt',
}

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/

function formatValue(key: string, value: string): string {
  if (key === 'from' || key === 'to' || key === 'status') {
    return (
      CLAIM_STATUS_LABELS[value as keyof typeof CLAIM_STATUS_LABELS] ??
      OTHER_STATUS_LABELS[value] ??
      value
    )
  }
  if (UUID.test(value)) return `#${shortId(value)}`
  if (ISO_DATE.test(value)) return formatDate(value)
  if (key === 'days') return `${value.replace('/', ' von ')} Tagen`
  return value
}

/**
 * The backend writes summaries as {@code key=value,key=value}. Turns them into labelled parts;
 * a text in another format is returned unchanged.
 */
export function parseAuditSummary(summary: string): SummaryPart[] {
  const parts = summary.split(',').map((part) => part.trim())
  if (parts.length === 0 || parts.some((part) => !/^[A-Za-z]+=[^=]+$/.test(part))) {
    return summary ? [{ label: 'Details', value: summary }] : []
  }
  return parts.map((part) => {
    const [key, value] = part.split('=')
    return { label: KEY_LABELS[key] ?? key, value: formatValue(key, value) }
  })
}
