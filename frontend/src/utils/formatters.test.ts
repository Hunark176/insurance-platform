import { describe, expect, it } from 'vitest'
import { countLabel } from './formatters'

describe('countLabel', () => {
  it('uses the singular only for exactly one', () => {
    expect(countLabel(1, 'Eintrag', 'Einträge')).toBe('1 Eintrag')
    expect(countLabel(0, 'Eintrag', 'Einträge')).toBe('0 Einträge')
    expect(countLabel(2, 'Eintrag', 'Einträge')).toBe('2 Einträge')
  })
})
