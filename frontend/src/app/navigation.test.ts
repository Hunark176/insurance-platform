import { describe, expect, it } from 'vitest'
import { NAV_ITEMS, canOpen, isViewId } from './navigation'

const item = (id: string) => NAV_ITEMS.find((entry) => entry.id === id)!

describe('navigation', () => {
  it('shows the public views to visitors who are not logged in', () => {
    for (const id of ['dashboard', 'claims', 'policies', 'products', 'payouts', 'creditNotes']) {
      expect(canOpen(item(id), [])).toBe(true)
    }
  })

  it('reserves customers for the clerk and the administrator', () => {
    expect(canOpen(item('customers'), [])).toBe(false)
    expect(canOpen(item('customers'), ['CUSTOMER'])).toBe(false)
    expect(canOpen(item('customers'), ['CLERK'])).toBe(true)
    expect(canOpen(item('customers'), ['ADMIN'])).toBe(true)
  })

  it('reserves the audit trail for the administrator', () => {
    expect(canOpen(item('audit'), ['CLERK'])).toBe(false)
    expect(canOpen(item('audit'), ['ADMIN'])).toBe(true)
  })

  it('only accepts known views in the url hash', () => {
    expect(isViewId('claims')).toBe(true)
    expect(isViewId('unknown')).toBe(false)
  })
})
