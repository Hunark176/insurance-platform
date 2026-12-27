import { useState, type FormEvent } from 'react'
import { createCustomer } from '@/api/customerService'
import { describeApiError } from '@/api/apiErrors'
import { Modal } from '@/components/ui/Modal'
import { Field, inputClass, primaryButtonClass, secondaryButtonClass } from '@/components/ui/forms'
import type { Customer } from '@/types/customer'

interface CreateCustomerDialogProps {
  open: boolean
  onClose: () => void
  onCreated: (customer: Customer) => void
}

export function CreateCustomerDialog({ open, onClose, onCreated }: CreateCustomerDialogProps) {
  const [customerNumber, setCustomerNumber] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [email, setEmail] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      const customer = await createCustomer({
        customerNumber: customerNumber.trim(),
        displayName: displayName.trim(),
        email: email.trim(),
      })
      setCustomerNumber('')
      setDisplayName('')
      setEmail('')
      onCreated(customer)
    } catch (failure) {
      setError(describeApiError(failure))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Modal
      open={open}
      title="Kunde anlegen"
      onClose={onClose}
      onSubmit={(event) => void submit(event)}
      footer={
        <>
          <button type="button" onClick={onClose} className={secondaryButtonClass}>
            Abbrechen
          </button>
          <button type="submit" disabled={submitting} className={primaryButtonClass}>
            {submitting ? 'Wird angelegt…' : 'Kunde anlegen'}
          </button>
        </>
      }
    >
      <Field label="Kundennummer" hint="Eindeutig, z. B. DEMO-2001.">
        <input
          required
          maxLength={50}
          value={customerNumber}
          onChange={(event) => setCustomerNumber(event.target.value)}
          className={inputClass}
        />
      </Field>
      <Field label="Name">
        <input
          required
          maxLength={200}
          value={displayName}
          onChange={(event) => setDisplayName(event.target.value)}
          className={inputClass}
        />
      </Field>
      <Field label="E-Mail">
        <input
          required
          type="email"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          className={inputClass}
        />
      </Field>
      {error && (
        <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </p>
      )}
    </Modal>
  )
}
