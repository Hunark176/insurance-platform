interface PaginationProps {
  page: number
  totalPages: number
  onPageChange: (page: number) => void
}

export function Pagination({ page, totalPages, onPageChange }: PaginationProps) {
  if (totalPages <= 1) {
    return null
  }
  const buttonClass =
    'rounded-lg border border-gray-300 bg-white px-3 py-1.5 text-sm font-medium text-gray-700 transition hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50'
  return (
    <div className="flex items-center justify-end gap-3 border-t border-gray-100 bg-gray-50 px-6 py-3 text-sm text-gray-500">
      <button
        type="button"
        disabled={page === 0}
        onClick={() => onPageChange(page - 1)}
        className={buttonClass}
      >
        Zurück
      </button>
      <span>
        Seite {page + 1} von {totalPages}
      </span>
      <button
        type="button"
        disabled={page + 1 >= totalPages}
        onClick={() => onPageChange(page + 1)}
        className={buttonClass}
      >
        Weiter
      </button>
    </div>
  )
}
