import { useCallback, useState, type FormEvent } from 'react'
import { History, Search } from 'lucide-react'
import { fetchAuditTrail } from '@/api/auditService'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { Spinner } from '@/components/ui/Spinner'
import { Field, inputClass, primaryButtonClass } from '@/components/ui/forms'
import { useRemoteData } from '@/hooks/useRemoteData'
import { countLabel } from '@/utils/formatters'
import { AuditTimeline } from './AuditTimeline'

const AUDIT_ENTITY_TYPES = [
  { value: 'CLAIM', label: 'Schadenfall' },
  { value: 'POLICY', label: 'Police' },
  { value: 'PRODUCT', label: 'Produkt' },
  { value: 'CUSTOMER', label: 'Kunde' },
  { value: 'PAYOUT', label: 'Auszahlung' },
  { value: 'CREDIT_NOTE', label: 'Gutschrift' },
  { value: 'INVOICE', label: 'Rechnung' },
] as const

interface Query {
  entityType: string
  entityId: string
}

export function AuditTrailView() {
  const [entityType, setEntityType] = useState<string>('CLAIM')
  const [entityId, setEntityId] = useState('')
  const [query, setQuery] = useState<Query | null>(null)

  const load = useCallback(
    () => fetchAuditTrail(query?.entityType ?? '', query?.entityId ?? '', 0, 100),
    [query],
  )
  const { data, loading, error } = useRemoteData(load, query !== null)

  const submit = (event: FormEvent) => {
    event.preventDefault()
    setQuery({ entityType, entityId: entityId.trim() })
  }

  return (
    <div>
      <PageHeader
        title="Audit-Trail"
        description="Lückenloser Verlauf aller Änderungen an einem Datensatz (nur Administratoren)"
      />
      <Card title="Datensatz suchen" description="Vollständige ID des Datensatzes eintragen.">
        <form
          onSubmit={submit}
          className="grid grid-cols-1 gap-4 p-6 sm:grid-cols-[14rem_1fr_auto] sm:items-end"
        >
          <Field label="Art">
            <select
              value={entityType}
              onChange={(event) => setEntityType(event.target.value)}
              className={inputClass}
            >
              {AUDIT_ENTITY_TYPES.map((type) => (
                <option key={type.value} value={type.value}>
                  {type.label}
                </option>
              ))}
            </select>
          </Field>
          <Field label="ID">
            <input
              required
              value={entityId}
              onChange={(event) => setEntityId(event.target.value)}
              placeholder="z. B. 01a2a37c-6f89-7edc-b96d-86d073adcecd"
              className={`${inputClass} font-mono`}
            />
          </Field>
          <button type="submit" className={primaryButtonClass}>
            <Search aria-hidden="true" className="h-4 w-4" />
            Verlauf anzeigen
          </button>
        </form>
      </Card>
      <div className="mt-6">
        {error && <Notice tone="error">{error}</Notice>}
        {query === null && (
          <Card>
            <EmptyState
              icon={History}
              title="Noch keine Abfrage"
              description="Wähle die Art des Datensatzes und trage die ID ein. In den Tabellen der Schadenfälle und Policen öffnet „Verlauf“ den Eintrag direkt."
            />
          </Card>
        )}
        {query !== null && loading && !data && <Spinner />}
        {query !== null && data && (
          <Card title="Verlauf" description={countLabel(data.totalElements, 'Eintrag', 'Einträge')}>
            <AuditTimeline entries={data.content} />
          </Card>
        )}
      </div>
    </div>
  )
}
