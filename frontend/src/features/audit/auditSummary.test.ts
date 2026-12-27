import { describe, expect, it } from 'vitest'
import { parseAuditSummary } from './auditSummary'

describe('parseAuditSummary', () => {
  it('shows a policy cancellation with translated status and a readable date', () => {
    expect(parseAuditSummary('from=ACTIVE,to=CANCELLED,effectiveOn=2026-12-27')).toEqual([
      { label: 'Vorher', value: 'Aktiv' },
      { label: 'Nachher', value: 'Storniert' },
      { label: 'Letzter gedeckter Tag', value: '27.12.2026' },
    ])
  })

  it('translates claim statuses', () => {
    expect(parseAuditSummary('from=RECEIVED,to=IN_REVIEW')).toEqual([
      { label: 'Vorher', value: 'Eingegangen' },
      { label: 'Nachher', value: 'In Prüfung' },
    ])
  })

  it('shortens ids and spells out the credited days', () => {
    expect(parseAuditSummary('policyId=00000000-0000-7000-8000-000000000005,days=138/366')).toEqual(
      [
        { label: 'Police', value: '#00000005' },
        { label: 'Gutgeschriebene Tage', value: '138 von 366 Tagen' },
      ],
    )
  })

  it('keeps an unknown format as plain text', () => {
    expect(parseAuditSummary('something happened')).toEqual([
      { label: 'Details', value: 'something happened' },
    ])
  })

  it('returns nothing for an empty summary', () => {
    expect(parseAuditSummary('')).toEqual([])
  })
})
