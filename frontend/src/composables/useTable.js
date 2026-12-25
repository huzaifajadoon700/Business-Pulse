import { computed, reactive, ref, watch } from 'vue'

// Sorting and paging for a list that is already loaded (and already filtered).
// columns: { key: 'field.path' or (row) => value }
export function useTable(source, columns) {
  const sortKey = ref('')
  const ascending = ref(true)
  const page = ref(1)
  const pageSize = ref(10)

  function valueOf(row, key) {
    const column = columns[key]
    return typeof column === 'function'
      ? column(row)
      : column.split('.').reduce((value, part) => value?.[part], row)
  }

  function compare(a, b) {
    if (typeof a === 'number' && typeof b === 'number') return a - b
    return String(a).localeCompare(String(b), undefined, { numeric: true, sensitivity: 'base' })
  }

  const isBlank = (value) => value === null || value === undefined || value === ''

  const sorted = computed(() => {
    const rows = source.value
    const key = sortKey.value
    if (!key) return rows

    const direction = ascending.value ? 1 : -1

    return [...rows].sort((first, second) => {
      const a = valueOf(first, key)
      const b = valueOf(second, key)
      // Empty values stay at the bottom in both directions
      if (isBlank(a) || isBlank(b)) return Number(isBlank(a)) - Number(isBlank(b))
      return compare(a, b) * direction
    })
  })

  const total = computed(() => sorted.value.length)
  const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
  const rows = computed(() => {
    const start = (page.value - 1) * pageSize.value
    return sorted.value.slice(start, start + pageSize.value)
  })

  // A new search or filter starts at page 1. Reloading the same records does not.
  watch(
    () => source.value.map((row) => row.id).join(),
    () => (page.value = 1),
  )
  watch(pageSize, () => (page.value = 1))

  // Click once for A to Z, again for Z to A, a third time for the original order
  function sort(key) {
    page.value = 1
    if (sortKey.value !== key) {
      sortKey.value = key
      ascending.value = true
    } else if (ascending.value) {
      ascending.value = false
    } else {
      sortKey.value = ''
    }
  }

  return reactive({ rows, total, page, pageSize, pageCount, sortKey, ascending, sort })
}
