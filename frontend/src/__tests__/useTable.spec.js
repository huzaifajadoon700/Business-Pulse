import { describe, expect, it } from 'vitest'
import { nextTick, ref } from 'vue'

import { useTable } from '../composables/useTable'

const rows = (...values) => values.map((value, index) => ({ id: index + 1, value }))

describe('useTable', () => {
  const ids = (table) => table.rows.map((row) => row.id)

  it('sorts numbers by size, keeps blanks last and restores the order', () => {
    const table = useTable(ref(rows(10, null, 9, 100)), { value: 'value' })

    table.sort('value')
    expect(ids(table)).toEqual([3, 1, 4, 2])
    table.sort('value')
    expect(ids(table)).toEqual([4, 1, 3, 2])
    table.sort('value')
    expect(ids(table)).toEqual([1, 2, 3, 4])
  })

  it('pages the rows and returns to page 1 when the list changes', async () => {
    const source = ref(rows(...Array(23).keys()))
    const table = useTable(source, {})

    table.page = 3
    expect(table.rows).toHaveLength(3)
    expect(table.pageCount).toBe(3)

    // Reloading the same records keeps the page
    source.value = [...source.value]
    await nextTick()
    expect(table.page).toBe(3)

    source.value = source.value.slice(0, 12)
    await nextTick()
    expect(table.page).toBe(1)
  })
})
