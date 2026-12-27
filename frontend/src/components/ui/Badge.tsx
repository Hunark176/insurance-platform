import type { ReactNode } from 'react'

export type BadgeTone = 'gray' | 'blue' | 'green' | 'amber' | 'red' | 'indigo'

const TONES: Record<BadgeTone, string> = {
  gray: 'bg-gray-50 text-gray-700 ring-gray-200',
  blue: 'bg-blue-50 text-blue-700 ring-blue-200',
  green: 'bg-green-50 text-green-700 ring-green-200',
  amber: 'bg-amber-50 text-amber-700 ring-amber-200',
  red: 'bg-red-50 text-red-700 ring-red-200',
  indigo: 'bg-indigo-50 text-indigo-700 ring-indigo-200',
}

interface BadgeProps {
  tone?: BadgeTone
  children: ReactNode
  title?: string
}

export function Badge({ tone = 'gray', children, title }: BadgeProps) {
  return (
    <span
      title={title}
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${TONES[tone]}`}
    >
      {children}
    </span>
  )
}
