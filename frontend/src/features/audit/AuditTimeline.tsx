import { Badge, type BadgeTone } from '@/components/ui/Badge'
import type { AuditEntry, CustomerHistoryPage } from '@/types/audit'
import { formatDateTime } from '@/utils/formatters'
import { shortId } from '@/utils/ids'
import { parseAuditSummary } from './auditSummary'

const ACTION_TONES: Record<string, BadgeTone> = {
  CREATED: 'green',
  STATUS_CHANGED: 'amber',
}

const ACTION_LABELS: Record<string, string> = {
  CREATED: 'Angelegt',
  STATUS_CHANGED: 'Status geändert',
}

const ENTITY_LABELS: Record<string, string> = {
  CUSTOMER: 'Kunde',
  POLICY: 'Police',
  CLAIM: 'Schadenfall',
  INVOICE: 'Rechnung',
  PAYOUT: 'Auszahlung',
  CREDIT_NOTE: 'Gutschrift',
}

interface AuditTimelineProps {
  entries: AuditEntry[] | CustomerHistoryPage['content']
  /** Names the record of each entry; needed when the history spans several records. */
  showEntity?: boolean
}

export function AuditTimeline({ entries, showEntity = false }: AuditTimelineProps) {
  if (entries.length === 0) {
    return (
      <p className="px-6 py-10 text-center text-sm text-gray-500">
        Zu diesem Datensatz gibt es keine Einträge.
      </p>
    )
  }
  return (
    <ol className="space-y-5 p-6">
      {entries.map((entry) => (
        <li key={entry.id} className="relative border-l-2 border-gray-200 pl-5">
          <span className="absolute -left-[7px] top-1.5 h-3 w-3 rounded-full border-2 border-white bg-indigo-500" />
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone={ACTION_TONES[entry.action] ?? 'gray'}>
              {ACTION_LABELS[entry.action] ?? entry.action}
            </Badge>
            {showEntity && (
              <span className="text-sm font-semibold text-gray-900">
                {ENTITY_LABELS[entry.entityType] ?? entry.entityType} #{shortId(entry.entityId)}
              </span>
            )}
            <span className="text-sm font-medium text-gray-900">{entry.actor}</span>
            <time dateTime={entry.occurredAt} className="text-xs text-gray-500">
              {formatDateTime(entry.occurredAt)}
            </time>
          </div>
          <dl className="mt-1.5 flex flex-wrap gap-x-5 gap-y-1 text-sm">
            {parseAuditSummary(entry.summary).map((part) => (
              <div key={part.label} className="flex gap-1.5">
                <dt className="text-gray-500">{part.label}:</dt>
                <dd className="font-medium text-gray-800">{part.value}</dd>
              </div>
            ))}
          </dl>
          {entry.requestId && (
            <p className="mt-0.5 font-mono text-xs text-gray-400">Request {entry.requestId}</p>
          )}
        </li>
      ))}
    </ol>
  )
}
