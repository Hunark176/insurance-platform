import { useState, type FormEvent } from 'react'
import { createProduct } from '@/api/productService'
import { describeApiError } from '@/api/apiErrors'
import { Modal } from '@/components/ui/Modal'
import { Field, inputClass, primaryButtonClass, secondaryButtonClass } from '@/components/ui/forms'
import { ALL_CLAIM_TYPES, claimTypeLabel } from '@/features/claims/claimTypes'
import type { ClaimType } from '@/types/claim'
import type { Product } from '@/types/product'

interface CreateProductDialogProps {
  open: boolean
  onClose: () => void
  onCreated: (product: Product) => void
}

export function CreateProductDialog({ open, onClose, onCreated }: CreateProductDialogProps) {
  const [code, setCode] = useState('')
  const [name, setName] = useState('')
  const [coverageLimit, setCoverageLimit] = useState('')
  const [premium, setPremium] = useState('')
  const [factor, setFactor] = useState('')
  const [claimTypes, setClaimTypes] = useState<ClaimType[]>([])
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const toggle = (type: ClaimType) =>
    setClaimTypes((current) =>
      current.includes(type) ? current.filter((entry) => entry !== type) : [...current, type],
    )

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (claimTypes.length === 0) {
      setError('Mindestens eine Schadenart auswählen.')
      return
    }
    setSubmitting(true)
    setError('')
    try {
      const product = await createProduct({
        code: code.trim(),
        name: name.trim(),
        coverageLimit: Number(coverageLimit),
        premium: Number(premium),
        annualAggregateFactor: factor === '' ? null : Number(factor),
        claimTypes: ALL_CLAIM_TYPES.filter((type) => claimTypes.includes(type)),
      })
      setCode('')
      setName('')
      setCoverageLimit('')
      setPremium('')
      setFactor('')
      setClaimTypes([])
      onCreated(product)
    } catch (failure) {
      setError(describeApiError(failure))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Modal
      open={open}
      title="Produkt anlegen"
      description="Das Produkt legt fest, welche Schadenarten gedeckt sind."
      onClose={onClose}
      onSubmit={(event) => void submit(event)}
      footer={
        <>
          <button type="button" onClick={onClose} className={secondaryButtonClass}>
            Abbrechen
          </button>
          <button type="submit" disabled={submitting} className={primaryButtonClass}>
            {submitting ? 'Wird angelegt…' : 'Produkt anlegen'}
          </button>
        </>
      }
    >
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <Field label="Code">
          <input
            required
            maxLength={50}
            value={code}
            onChange={(event) => setCode(event.target.value)}
            className={inputClass}
            placeholder="z. B. REISE-PLUS"
          />
        </Field>
        <Field label="Name">
          <input
            required
            maxLength={200}
            value={name}
            onChange={(event) => setName(event.target.value)}
            className={inputClass}
          />
        </Field>
        <Field label="Deckungssumme in Euro">
          <input
            required
            type="number"
            min="0.01"
            step="0.01"
            value={coverageLimit}
            onChange={(event) => setCoverageLimit(event.target.value)}
            className={inputClass}
          />
        </Field>
        <Field label="Prämie in Euro">
          <input
            required
            type="number"
            min="0"
            step="0.01"
            value={premium}
            onChange={(event) => setPremium(event.target.value)}
            className={inputClass}
          />
        </Field>
      </div>
      <Field
        label="Jahreshöchstleistung (Faktor, optional)"
        hint="z. B. 2 = alle Schäden eines Versicherungsjahres zusammen höchstens 2 × Deckungssumme."
      >
        <input
          type="number"
          min="1"
          max="10"
          step="1"
          value={factor}
          onChange={(event) => setFactor(event.target.value)}
          className={inputClass}
        />
      </Field>
      <fieldset>
        <legend className="mb-2 text-sm font-medium text-gray-700">Gedeckte Schadenarten</legend>
        <div className="grid grid-cols-2 gap-2">
          {ALL_CLAIM_TYPES.map((type) => (
            <label
              key={type}
              className="flex items-center gap-2 rounded-lg border border-gray-200 px-3 py-2 text-sm text-gray-700"
            >
              <input
                type="checkbox"
                checked={claimTypes.includes(type)}
                onChange={() => toggle(type)}
                className="h-4 w-4 rounded border-gray-300 text-indigo-600"
              />
              {claimTypeLabel(type)}
            </label>
          ))}
        </div>
      </fieldset>
      {error && (
        <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </p>
      )}
    </Modal>
  )
}
