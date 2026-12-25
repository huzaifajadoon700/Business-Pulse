<script setup>
import { computed, onMounted, ref } from 'vue'
import { Download, FileBarChart, Search } from 'lucide-vue-next'

import reportService from '../../services/reportService'
import { useAuth } from '../../stores/auth'

const PAGE_SIZE = 25

// statuses: value sent to the backend and the label shown
const REPORTS = {
  sales: {
    label: 'Sales',
    search: 'Customer or order number',
    statuses: { Pending: 'Pending', Processing: 'Processing', Completed: 'Completed', Cancelled: 'Cancelled' },
  },
  invoices: {
    label: 'Invoices',
    search: 'Customer or invoice number',
    statuses: { UNPAID: 'Unpaid', PARTIALLY_PAID: 'Partially paid', PAID: 'Paid', OVERDUE: 'Overdue', CANCELLED: 'Cancelled' },
  },
  purchases: {
    label: 'Purchases',
    search: 'Supplier or purchase number',
    statuses: { ORDERED: 'Ordered', PARTIALLY_RECEIVED: 'Partially received', RECEIVED: 'Received', CANCELLED: 'Cancelled' },
  },
  expenses: { label: 'Expenses', search: 'Category or description' },
  'stock-valuation': { label: 'Stock Valuation', search: 'Product, SKU or category', noDates: true },
  payroll: {
    label: 'Payroll',
    search: 'Employee or department',
    statuses: { DRAFT: 'Draft', PROCESSED: 'Processed', PAID: 'Paid' },
    adminOnly: true,
  },
  'profit-loss': { label: 'Profit and Loss', adminOnly: true },
  'cash-flow': {
    label: 'Cash Flow',
    search: 'Type or details',
    statuses: { IN: 'Money in', OUT: 'Money out' },
    statusLabel: 'Direction',
    adminOnly: true,
  },
}

const PERIODS = {
  month: 'This month',
  lastMonth: 'Last month',
  year: 'This year',
  lastYear: 'Last year',
  all: 'All time',
  custom: 'Choose dates',
}

const { isAdmin } = useAuth()

const visibleReports = computed(() =>
  Object.entries(REPORTS).filter(([, report]) => isAdmin.value || !report.adminOnly),
)

const type = ref('sales')
const period = ref('month')
const range = ref(periodRange('month'))
const status = ref('')
const search = ref('')

const report = ref(null)
const shownRequest = ref(null)
const page = ref(1)
const loading = ref(false)
const downloading = ref(false)
const error = ref('')

const config = computed(() => REPORTS[type.value])
const pageCount = computed(() =>
  Math.max(1, Math.ceil((report.value?.records.length || 0) / PAGE_SIZE)),
)
const pageRows = computed(
  () => report.value?.records.slice((page.value - 1) * PAGE_SIZE, page.value * PAGE_SIZE) || [],
)

function toDateInput(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${String(date.getDate()).padStart(2, '0')}`
}

function periodRange(name) {
  const today = new Date()
  const year = today.getFullYear()
  const month = today.getMonth()

  const ranges = {
    month: [new Date(year, month, 1), new Date(year, month + 1, 0)],
    lastMonth: [new Date(year, month - 1, 1), new Date(year, month, 0)],
    year: [new Date(year, 0, 1), new Date(year, 11, 31)],
    lastYear: [new Date(year - 1, 0, 1), new Date(year - 1, 11, 31)],
  }

  return ranges[name]
    ? { from: toDateInput(ranges[name][0]), to: toDateInput(ranges[name][1]) }
    : { from: '', to: '' }
}

function selectPeriod() {
  if (period.value !== 'custom') range.value = periodRange(period.value)
}

function selectType() {
  status.value = ''
  search.value = ''
  generate()
}

const currentRequest = () => ({
  type: type.value,
  params: {
    from: config.value.noDates ? undefined : range.value.from || undefined,
    to: config.value.noDates ? undefined : range.value.to || undefined,
    status: status.value || undefined,
    search: search.value.trim() || undefined,
  },
})

let latestRequest = 0

async function generate() {
  const request = currentRequest()
  const id = ++latestRequest

  loading.value = true
  error.value = ''

  try {
    const response = await reportService.getTable(request.type, request.params)
    // Ignore an old answer when another report was requested meanwhile
    if (id !== latestRequest) return
    report.value = response.data
    shownRequest.value = request
    page.value = 1
  } catch (err) {
    if (id !== latestRequest) return
    report.value = null
    error.value = err.response?.data?.message || 'Unable to load this report. Please try again.'
  } finally {
    if (id === latestRequest) loading.value = false
  }
}

// Downloads exactly what is on screen, even if a filter was changed since
async function download(format) {
  const { type: shownType, params } = shownRequest.value
  downloading.value = true
  error.value = ''

  try {
    const response = await reportService.exportTable(shownType, { ...params, format })
    const url = URL.createObjectURL(response.data)
    const link = document.createElement('a')
    link.href = url
    link.download = `${shownType}-report-${toDateInput(new Date())}.${format}`
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    error.value = 'Unable to download the report. Please try again.'
  } finally {
    downloading.value = false
  }
}

function format(value, valueType) {
  if (value === null || value === undefined || value === '') return '—'

  if (valueType === 'money') {
    return new Intl.NumberFormat('en-PK', {
      style: 'currency',
      currency: 'PKR',
      maximumFractionDigits: 2,
    }).format(Number(value))
  }

  if (valueType === 'date') {
    const [year, month, day] = value.split('-').map(Number)
    return new Date(year, month - 1, day).toLocaleDateString('en-PK', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    })
  }

  return value
}

const isNumeric = (column) => column.type === 'money' || column.type === 'number'

onMounted(generate)
</script>

<template>
  <section class="report-builder">
    <h3>Business Reports</h3>
    <p class="hint">Filter a report, then download it as CSV or PDF.</p>

    <form class="controls" @submit.prevent="generate">
      <label>
        Report
        <select v-model="type" name="report" @change="selectType">
          <option v-for="[value, item] in visibleReports" :key="value" :value="value">
            {{ item.label }}
          </option>
        </select>
      </label>

      <template v-if="!config.noDates">
        <label>
          Period
          <select v-model="period" name="period" @change="selectPeriod">
            <option v-for="(label, value) in PERIODS" :key="value" :value="value">{{ label }}</option>
          </select>
        </label>
        <template v-if="period === 'custom'">
          <label>From <input v-model="range.from" name="from" type="date" /></label>
          <label>To <input v-model="range.to" name="to" type="date" /></label>
        </template>
      </template>

      <label v-if="config.statuses">
        {{ config.statusLabel || 'Status' }}
        <select v-model="status" name="status">
          <option value="">All</option>
          <option v-for="(label, value) in config.statuses" :key="value" :value="value">
            {{ label }}
          </option>
        </select>
      </label>

      <label v-if="config.search">
        Search
        <span class="search-box">
          <Search :size="15" />
          <input v-model="search" name="search" :placeholder="config.search" />
        </span>
      </label>

      <button type="submit" class="primary" :disabled="loading">
        {{ loading ? 'Loading...' : 'Generate Report' }}
      </button>
    </form>

    <div v-if="error" class="error">{{ error }}</div>

    <template v-if="report">
      <div class="summary">
        <div v-for="item in report.summary" :key="item.label">
          <span>{{ item.label }}</span>
          <strong :class="{ negative: item.type === 'money' && item.value < 0 }">
            {{ format(item.value, item.type) }}
          </strong>
        </div>
      </div>

      <div class="toolbar">
        <h4>{{ report.title }} ({{ report.records.length }} rows)</h4>
        <div>
          <button type="button" :disabled="loading || downloading" @click="download('csv')">
            <Download :size="15" /> Export CSV
          </button>
          <button type="button" :disabled="loading || downloading" @click="download('pdf')">
            <Download :size="15" /> Export PDF
          </button>
        </div>
      </div>

      <div v-if="!report.records.length" class="empty">
        <FileBarChart :size="30" />
        <strong>No records for these filters</strong>
      </div>

      <div v-else class="table-scroll">
        <table>
          <thead>
            <tr>
              <th v-for="column in report.columns" :key="column.key" :class="{ number: isNumeric(column) }">
                {{ column.label }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(record, index) in pageRows" :key="index">
              <td
                v-for="column in report.columns"
                :key="column.key"
                :class="{ number: isNumeric(column), negative: column.type === 'money' && record[column.key] < 0 }"
              >
                {{ format(record[column.key], column.type) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="pageCount > 1" class="pager">
        <button type="button" :disabled="page === 1" @click="page--">Previous</button>
        <span>Page {{ page }} of {{ pageCount }}</span>
        <button type="button" :disabled="page === pageCount" @click="page++">Next</button>
      </div>
    </template>
  </section>
</template>

<style scoped>
.report-builder { margin-bottom: 22px; padding: 22px; border: 1px solid var(--border, #edf0f5); border-radius: 13px; background: var(--surface, white); color: var(--text-primary, #172033); }
h3 { margin: 0 0 5px; font-size: 16px; }
h4 { margin: 0; font-size: 14px; }
.hint { margin: 0 0 16px; color: var(--text-secondary, #8490a4); font-size: 13px; }
.controls { display: flex; flex-wrap: wrap; align-items: flex-end; gap: 12px; margin-bottom: 16px; }
.controls label { display: flex; flex-direction: column; gap: 6px; color: var(--text-secondary, #64748b); font-size: 12px; font-weight: 600; }
select, input { box-sizing: border-box; max-width: 100%; padding: 10px 11px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; background: var(--surface, white); color: var(--text-primary, #172033); font-size: 13px; }
.search-box { display: flex; align-items: center; gap: 8px; padding-left: 11px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; }
.search-box input { width: 220px; border: 0; outline: 0; background: transparent; }
button { display: inline-flex; align-items: center; justify-content: center; gap: 7px; padding: 10px 15px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; background: var(--surface, white); color: var(--text-primary, #344054); font-size: 13px; font-weight: 600; cursor: pointer; }
button.primary { border-color: #4f46e5; background: #4f46e5; color: white; }
button:disabled { opacity: .55; cursor: not-allowed; }
.error { margin-bottom: 14px; padding: 12px 15px; border-radius: 9px; background: #fff1f0; color: #c62828; font-size: 13px; }
.summary { display: flex; flex-wrap: wrap; gap: 12px; margin-bottom: 18px; }
.summary div { flex: 1 1 170px; padding: 14px; border-radius: 10px; background: var(--surface-muted, #f8fafc); }
.summary span { display: block; margin-bottom: 6px; color: var(--text-secondary, #8490a4); font-size: 12px; }
.summary strong { font-size: 18px; overflow-wrap: anywhere; }
.toolbar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.toolbar div { display: flex; flex-wrap: wrap; gap: 10px; }
.table-scroll { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; white-space: nowrap; }
th { padding: 12px 13px; background: var(--surface-muted, #f8fafc); color: var(--text-secondary, #8490a4); font-size: 11px; text-align: left; text-transform: uppercase; }
td { max-width: 260px; overflow: hidden; text-overflow: ellipsis; padding: 12px 13px; border-top: 1px solid var(--border, #edf0f5); font-size: 12px; }
.number { text-align: right; font-variant-numeric: tabular-nums; }
.negative { color: #dc2626; }
.empty { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px; min-height: 150px; color: var(--text-secondary, #8490a4); font-size: 13px; }
.pager { display: flex; align-items: center; justify-content: flex-end; gap: 12px; margin-top: 14px; font-size: 12px; }
@media (max-width: 700px) {
  .controls { flex-direction: column; align-items: stretch; }
  .search-box input { width: 100%; }
}
</style>
