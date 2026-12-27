import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { AuditEntry } from '@/types/audit'
import { AuditTimeline } from './AuditTimeline'

const entry: AuditEntry = {
  id: '1',
  occurredAt: '2026-12-27T18:37:16Z',
  actor: 'admin',
  action: 'STATUS_CHANGED',
  entityType: 'POLICY',
  entityId: '00000000-0000-7000-8000-000000000005',
  requestId: 'req-1',
  summary: 'from=ACTIVE,to=CANCELLED,effectiveOn=2026-12-27',
}

describe('AuditTimeline', () => {
  it('shows who did what, with a readable summary instead of key=value text', () => {
    render(<AuditTimeline entries={[entry]} />)

    expect(screen.getByText('Status geändert')).toBeInTheDocument()
    expect(screen.getByText('admin')).toBeInTheDocument()
    expect(screen.getByText('Aktiv')).toBeInTheDocument()
    expect(screen.getByText('Storniert')).toBeInTheDocument()
    expect(screen.queryByText(/from=ACTIVE/)).not.toBeInTheDocument()
  })

  it('says so when there are no entries', () => {
    render(<AuditTimeline entries={[]} />)

    expect(screen.getByText(/keine Einträge/)).toBeInTheDocument()
  })
})
