import type { ReactNode } from 'react'

export type NoticeTone = 'success' | 'error' | 'info'

const STYLES: Record<NoticeTone, string> = {
  success: 'border-green-200 bg-green-50 text-green-800',
  error: 'border-red-200 bg-red-50 text-red-800',
  info: 'border-blue-200 bg-blue-50 text-blue-800',
}

interface NoticeProps {
  tone: NoticeTone
  children: ReactNode
  className?: string
}

export function Notice({ tone, children, className = '' }: NoticeProps) {
  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className={`mb-6 rounded-xl border px-4 py-3 text-left text-sm ${STYLES[tone]} ${className}`}
    >
      {children}
    </div>
  )
}
