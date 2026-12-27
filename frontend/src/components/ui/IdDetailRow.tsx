import { useState } from 'react'
import { Check, Copy } from 'lucide-react'

interface IdDetailRowProps {
  colSpan: number
  label: string
  id: string
}

/** Table row that reveals the technical id of the row above; hidden by default to save width. */
export function IdDetailRow({ colSpan, label, id }: IdDetailRowProps) {
  const [copied, setCopied] = useState(false)

  const copy = () => {
    void navigator.clipboard?.writeText(id).then(() => {
      setCopied(true)
      window.setTimeout(() => setCopied(false), 1500)
    })
  }

  return (
    <tr className="bg-gray-50">
      <td colSpan={colSpan} className="px-4 py-2 text-xs text-gray-600">
        <span className="font-semibold text-gray-700">{label}</span>{' '}
        <code className="rounded bg-white px-1.5 py-0.5 font-mono text-gray-800 ring-1 ring-inset ring-gray-200">
          {id}
        </code>
        <button
          type="button"
          onClick={copy}
          className="ml-2 inline-flex items-center gap-1 rounded-md px-2 py-0.5 font-medium text-indigo-700 hover:bg-indigo-50"
        >
          {copied ? (
            <Check aria-hidden="true" className="h-3.5 w-3.5" />
          ) : (
            <Copy aria-hidden="true" className="h-3.5 w-3.5" />
          )}
          {copied ? 'Kopiert' : 'Kopieren'}
        </button>
      </td>
    </tr>
  )
}
