import { describe, it, expect } from 'vitest'
import { toDateInput } from './date'

describe('toDateInput', () => {
  it('uses the local calendar date just after midnight', () => {
    expect(toDateInput(new Date(2026, 0, 5, 0, 30))).toBe('2026-01-05')
  })
})
