import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { CheckCircle2, XCircle } from 'lucide-react'
import { describeApiError } from '@/api/apiErrors'
import { fetchCustomers } from '@/api/customerService'
import { issuePolicy } from '@/api/policyService'
import { fetchProducts } from '@/api/productService'
import { checkUnderwriting } from '@/api/underwritingService'
import { Badge } from '@/components/ui/Badge'
import { Modal } from '@/components/ui/Modal'
import { Field, inputClass, primaryButtonClass, secondaryButtonClass } from '@/components/ui/forms'
import { claimTypeLabel } from '@/features/claims/claimTypes'
import { useRemoteData } from '@/hooks/useRemoteData'
import type { Policy } from '@/types/policy'
import type { UnderwritingResult } from '@/types/underwriting'
import { todayIso } from '@/utils/dates'
import { formatCurrency } from '@/utils/formatters'
import { randomId } from '@/utils/ids'

interface IssuePolicyDialogProps {
  open: boolean
  onClose: () => void
  onIssued: (policy: Policy) => void
}

function addYear(date: string): string {
  const next = new Date(`${date}T00:00:00Z`)
  next.setUTCFullYear(next.getUTCFullYear() + 1)
  next.setUTCDate(next.getUTCDate() - 1)
  return next.toISOString().slice(0, 10)
}

export function IssuePolicyDialog({ open, onClose, onIssued }: IssuePolicyDialogProps) {
  const loadCustomers = useCallback(() => fetchCustomers(0, 100), [])
  const customers = useRemoteData(loadCustomers, open)
  const products = useRemoteData(fetchProducts, open)
  const [customerId, setCustomerId] = useState('')
  const [productId, setProductId] = useState('')
  const [validFrom, setValidFrom] = useState(todayIso())
  const [validTo, setValidTo] = useState(addYear(todayIso()))
  const [eligibility, setEligibility] = useState<UnderwritingResult | null>(null)
  const [checking, setChecking] = useState(false)
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  // One key per opened form: a retry after a network error does not issue a second policy.
  const idempotencyKey = useRef(randomId())

  useEffect(() => {
    if (open) idempotencyKey.current = randomId()
  }, [open])

  const product = products.data?.find((entry) => entry.id === productId)
  const customerOptions = customers.data?.content ?? []

  // Underwriting decides whether the combination can be issued; check as soon as both are chosen.
  useEffect(() => {
    if (!open || customerId === '' || productId === '') {
      return
    }
    let active = true
    const timer = window.setTimeout(() => {
      setChecking(true)
      setEligibility(null)
      checkUnderwriting(customerId, productId)
        .then((result) => {
          if (active) setEligibility(result)
        })
        .catch((failure: unknown) => {
          if (active) setError(describeApiError(failure))
        })
        .finally(() => {
          if (active) setChecking(false)
        })
    }, 0)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [open, customerId, productId])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      const policy = await issuePolicy(
        { customerId, productId, validFrom, validTo },
        idempotencyKey.current,
      )
      setCustomerId('')
      setProductId('')
      setEligibility(null)
      onIssued(policy)
    } catch (failure) {
      setError(describeApiError(failure))
    } finally {
      setSubmitting(false)
    }
  }

  const loadError = customers.error || products.error
  const eligible = eligibility?.eligible === true

  return (
    <Modal
      open={open}
      title="Police ausstellen"
      description="Deckungssumme, Prämie und Schadenarten werden vom Produkt in die Police übernommen."
      onClose={onClose}
      onSubmit={(event) => void submit(event)}
      footer={
        <>
          <button type="button" onClick={onClose} className={secondaryButtonClass}>
            Abbrechen
          </button>
          <button
            type="submit"
            disabled={submitting || checking || !eligible}
            className={primaryButtonClass}
          >
            {submitting ? 'Wird ausgestellt…' : 'Police ausstellen'}
          </button>
        </>
      }
    >
      <Field label="Kunde">
        <select
          required
          value={customerId}
          onChange={(event) => {
            setCustomerId(event.target.value)
            setEligibility(null)
          }}
          className={inputClass}
        >
          <option value="">Kunde wählen…</option>
          {customerOptions.map((customer) => (
            <option key={customer.id} value={customer.id}>
              {customer.displayName} ({customer.customerNumber})
              {customer.active ? '' : ' – inaktiv'}
            </option>
          ))}
        </select>
      </Field>
      <Field label="Produkt">
        <select
          required
          value={productId}
          onChange={(event) => {
            setProductId(event.target.value)
            setEligibility(null)
          }}
          className={inputClass}
        >
          <option value="">Produkt wählen…</option>
          {(products.data ?? []).map((entry) => (
            <option key={entry.id} value={entry.id}>
              {entry.name}
              {entry.active ? '' : ' – inaktiv'}
            </option>
          ))}
        </select>
      </Field>
      {product && (
        <div className="rounded-xl bg-gray-50 p-4 text-sm">
          <p className="text-gray-700">
            Deckungssumme <strong>{formatCurrency(product.coverageLimit)}</strong> · Prämie{' '}
            <strong>{formatCurrency(product.premium)}</strong>
          </p>
          <div className="mt-2 flex flex-wrap gap-2">
            {product.claimTypes.map((type) => (
              <Badge key={type} tone="indigo">
                {claimTypeLabel(type)}
              </Badge>
            ))}
          </div>
        </div>
      )}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <Field label="Beginn">
          <input
            type="date"
            required
            value={validFrom}
            onChange={(event) => setValidFrom(event.target.value)}
            className={inputClass}
          />
        </Field>
        <Field label="Ende (einschließlich)">
          <input
            type="date"
            required
            value={validTo}
            min={validFrom}
            onChange={(event) => setValidTo(event.target.value)}
            className={inputClass}
          />
        </Field>
      </div>
      {checking && <p className="text-sm text-gray-500">Zeichnungsprüfung läuft…</p>}
      {eligibility && (
        <p
          role="status"
          className={`flex items-start gap-2 rounded-lg px-3 py-2 text-sm ${
            eligible ? 'bg-green-50 text-green-800' : 'bg-red-50 text-red-800'
          }`}
        >
          {eligible ? (
            <CheckCircle2 aria-hidden="true" className="mt-0.5 h-4 w-4 shrink-0" />
          ) : (
            <XCircle aria-hidden="true" className="mt-0.5 h-4 w-4 shrink-0" />
          )}
          <span>
            {eligible
              ? 'Die Zeichnungsprüfung ist bestanden. Kunde und Produkt sind aktiv.'
              : 'Die Police kann nicht ausgestellt werden: Kunde oder Produkt ist nicht aktiv.'}
          </span>
        </p>
      )}
      {(error || loadError) && (
        <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">
          {error || loadError}
        </p>
      )}
    </Modal>
  )
}
