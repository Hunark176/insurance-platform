import { ArrowDown, ArrowUp } from 'lucide-react'

interface SortBarProps<F extends string> {
  options: { field: F; label: string }[]
  field: F
  direction: 'asc' | 'desc'
  onSort: (field: F) => void
}

/** Sort buttons above a list; the active one shows the direction. */
export function SortBar<F extends string>({ options, field, direction, onSort }: SortBarProps<F>) {
  return (
    <div className="flex flex-wrap items-center gap-2 border-t border-gray-100 px-6 py-3 text-sm">
      <span className="text-xs font-semibold uppercase tracking-wider text-gray-500">
        Sortieren nach
      </span>
      {options.map((option) => {
        const active = option.field === field
        return (
          <button
            key={option.field}
            type="button"
            onClick={() => onSort(option.field)}
            aria-pressed={active}
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-semibold transition ${
              active
                ? 'bg-indigo-50 text-indigo-700 ring-1 ring-inset ring-indigo-200'
                : 'text-gray-600 ring-1 ring-inset ring-gray-200 hover:bg-gray-50'
            }`}
          >
            {option.label}
            {active &&
              (direction === 'asc' ? (
                <ArrowUp aria-hidden="true" className="h-3 w-3" />
              ) : (
                <ArrowDown aria-hidden="true" className="h-3 w-3" />
              ))}
          </button>
        )
      })}
    </div>
  )
}
