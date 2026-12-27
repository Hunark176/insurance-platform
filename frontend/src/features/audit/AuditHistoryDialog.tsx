import { useCallback } from 'react'
import { fetchAuditTrail } from '@/api/auditService'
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
  const load = useCallback(
    () => fetchAuditTrail(entity?.type ?? '', entity?.id ?? '', 0, 100),
    [entity],
  )
  const { data, loading, error } = useRemoteData(load, entity !== null)

  return (
    <Modal
      open={entity !== null}
      title={`Verlauf: ${entity?.label ?? ''}`}
      description="Alle protokollierten Änderungen an diesem Datensatz."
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
      {data && <AuditTimeline entries={data.content} />}
    </Modal>
  )
}
