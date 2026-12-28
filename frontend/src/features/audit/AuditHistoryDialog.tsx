import { useCallback } from 'react'
import { fetchAuditTrail, fetchCustomerHistory } from '@/api/auditService'
import { Modal } from '@/components/ui/Modal'
import { Notice } from '@/components/ui/Notice'
import { Spinner } from '@/components/ui/Spinner'
import { secondaryButtonClass } from '@/components/ui/forms'
import { useRemoteData } from '@/hooks/useRemoteData'
import { AuditTimeline } from './AuditTimeline'

interface AuditHistoryDialogProps {
  /** The entity whose history is shown; {@code null} keeps the dialog closed. */
  entity: { type: string; id: string; label: string } | null
  onClose: () => void
}

export function AuditHistoryDialog({ entity, onClose }: AuditHistoryDialogProps) {
  // A customer's history spans their policies, claims and billing documents as well.
  const isCustomer = entity?.type === 'CUSTOMER'
  const load = useCallback(
    () =>
      entity?.type === 'CUSTOMER'
        ? fetchCustomerHistory(entity.id, 0, 100)
        : fetchAuditTrail(entity?.type ?? '', entity?.id ?? '', 0, 100),
    [entity],
  )
  const { data, loading, error } = useRemoteData(load, entity !== null)

  return (
    <Modal
      open={entity !== null}
      title={`Verlauf: ${entity?.label ?? ''}`}
      description={
        isCustomer
          ? 'Alle protokollierten Änderungen zum Kunden, seinen Policen, Schadenfällen und Abrechnungen.'
          : 'Alle protokollierten Änderungen an diesem Datensatz.'
      }
      onClose={onClose}
      wide
      footer={
        <button type="button" onClick={onClose} className={secondaryButtonClass}>
          Schließen
        </button>
      }
    >
      {error && <Notice tone="error">{error}</Notice>}
      {loading && !data && <Spinner />}
      {data && data.totalElements > data.content.length && (
        <Notice tone="info">
          Angezeigt werden die neuesten {data.content.length} von {data.totalElements} Einträgen.
        </Notice>
      )}
      {data && <AuditTimeline entries={data.content} showEntity={isCustomer} />}
    </Modal>
  )
}
