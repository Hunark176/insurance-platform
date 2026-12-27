import { useState } from 'react'
import { Modal } from '@/components/ui/Modal'
import { Field, inputClass, secondaryButtonClass } from '@/components/ui/forms'
import { useAuth } from '@/features/auth/useAuth'
import type { Policy } from '@/types/policy'
import { todayIso } from '@/utils/dates'
import { formatDate } from '@/utils/formatters'
import { shortId } from '@/utils/ids'

interface PolicyActionsProps {
  policy: Policy
  cancelling: boolean
  /** Resolves to true when the cancellation succeeded. */
  onCancel: (id: string, effectiveOn: string) => Promise<boolean>
  onLoginRequired: () => void
}

const cancelButtonClass =
  'rounded-lg border border-red-300 px-3 py-1.5 text-xs font-medium text-red-700 transition hover:bg-red-50'

export function PolicyActions({
  policy,
  cancelling,
  onCancel,
  onLoginRequired,
}: PolicyActionsProps) {
  const { session, hasAnyRole } = useAuth()
  const [confirming, setConfirming] = useState(false)
  const [effectiveOn, setEffectiveOn] = useState(todayIso())

  if (policy.status !== 'ACTIVE') {
    return policy.cancelledOn ? (
      <span className="text-xs text-gray-500">gedeckt bis {policy.cancelledOn}</span>
    ) : (
      <span className="text-xs text-gray-400">–</span>
    )
  }

  if (session === null) {
    return (
      <button
        type="button"
        onClick={onLoginRequired}
        className="rounded-lg border border-gray-300 px-3 py-1.5 text-xs font-medium text-gray-700 transition hover:bg-gray-100"
      >
        Stornieren
      </button>
    )
  }

  if (!hasAnyRole('CLERK', 'ADMIN')) {
    return <span className="text-xs text-gray-400">Nur Sachbearbeiter</span>
  }

  return (
    <>
      <button type="button" onClick={() => setConfirming(true)} className={cancelButtonClass}>
        Stornieren
      </button>
      <Modal
        open={confirming}
        title={`Police #${shortId(policy.id)} stornieren`}
        description={`${policy.customerName} · ${policy.productName} · Laufzeit bis ${formatDate(policy.validTo)}`}
        onClose={() => setConfirming(false)}
        onSubmit={(event) => {
          event.preventDefault()
          void onCancel(policy.id, effectiveOn).then((ok) => {
            if (ok) setConfirming(false)
          })
        }}
        footer={
          <>
            <button
              type="button"
              onClick={() => setConfirming(false)}
              className={secondaryButtonClass}
            >
              Abbrechen
            </button>
            <button
              type="submit"
              disabled={cancelling}
              className="inline-flex items-center justify-center rounded-lg bg-red-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-red-700 disabled:opacity-60"
            >
              {cancelling ? '…' : 'Storno bestätigen'}
            </button>
          </>
        }
      >
        <Field label="Letzter gedeckter Tag">
          <input
            type="date"
            required
            value={effectiveOn}
            min={todayIso()}
            max={policy.validTo}
            onChange={(event) => setEffectiveOn(event.target.value)}
            className={inputClass}
          />
        </Field>
        <p className="text-sm text-gray-500">
          Schäden bis einschließlich diesem Tag bleiben gedeckt. Die anteilige Prämie für die
          restliche Laufzeit wird als Gutschrift erstellt.
        </p>
      </Modal>
    </>
  )
}
