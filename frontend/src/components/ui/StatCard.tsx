import type { LucideIcon } from 'lucide-react'

interface StatCardProps {
  label: string
  value: string | number
  hint?: string
  icon?: LucideIcon
  tone?: 'indigo' | 'green' | 'amber' | 'red' | 'blue'
}

const ICON_TONES = {
  indigo: 'bg-indigo-50 text-indigo-600',
  green: 'bg-green-50 text-green-600',
  amber: 'bg-amber-50 text-amber-600',
  red: 'bg-red-50 text-red-600',
  blue: 'bg-blue-50 text-blue-600',
}

export function StatCard({ label, value, hint, icon: Icon, tone = 'indigo' }: StatCardProps) {
  return (
    <div className="flex items-start justify-between gap-4 rounded-2xl border border-gray-200 bg-white p-5 text-left shadow-sm">
      <div>
        <p className="text-sm font-medium text-gray-500">{label}</p>
        <p className="mt-2 text-2xl font-bold text-gray-900">{value}</p>
        {hint && <p className="mt-1 text-xs text-gray-500">{hint}</p>}
      </div>
      {Icon && (
        <span className={`rounded-xl p-2.5 ${ICON_TONES[tone]}`}>
          <Icon aria-hidden="true" className="h-5 w-5" />
        </span>
      )}
    </div>
  )
}
