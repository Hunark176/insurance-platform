interface SpinnerProps {
  label?: string
}

export function Spinner({ label = 'Wird geladen…' }: SpinnerProps) {
  return (
    <div role="status" className="px-6 py-16 text-center text-sm text-gray-500">
      <div className="mx-auto mb-3 h-8 w-8 animate-spin rounded-full border-4 border-gray-200 border-t-indigo-600" />
      {label}
    </div>
  )
}
