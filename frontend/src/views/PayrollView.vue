<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted, watch } from 'vue'
import {
  Banknote,
  Plus,
  Search,
  Download,
  Eye,
  Pencil,
  Trash2,
  CreditCard,
  RefreshCw,
  X,
  Wallet,
  CircleDollarSign,
  Clock,
  CheckCircle2,
  AlertCircle,
  CalendarPlus,
  Undo2,
} from 'lucide-vue-next'

import payrollService from '../services/payrollService'

const months = [
  'January',
  'February',
  'March',
  'April',
  'May',
  'June',
  'July',
  'August',
  'September',
  'October',
  'November',
  'December',
]

const paymentMethods = ['Cash', 'Bank Transfer', 'Cheque', 'Online Payment']

const now = new Date()
const currentYear = now.getFullYear()
const years = Array.from({ length: 7 }, (_, index) => currentYear + 1 - index)

// Local date, so it does not slip to yesterday in the early morning
const today = [
  currentYear,
  String(now.getMonth() + 1).padStart(2, '0'),
  String(now.getDate()).padStart(2, '0'),
].join('-')

const payrolls = ref([])
const employees = ref([])

const loading = ref(false)
const saving = ref(false)
const busyId = ref(null)
const error = ref('')
const success = ref('')

// An empty month or year means "all"
const monthFilter = ref(now.getMonth() + 1)
const yearFilter = ref(currentYear)
const statusFilter = ref('ALL')
const searchQuery = ref('')

// Only one modal is open at a time: 'form', 'payment', 'details' or null
const modal = ref(null)
const selected = ref(null)

const form = ref({})
const paymentForm = ref({})

const periodLabel = (item) => `${months[item.month - 1]} ${item.year}`

const canGenerate = computed(() => Boolean(monthFilter.value && yearFilter.value))

const filteredPayrolls = computed(() => {
  const query = searchQuery.value.trim().toLowerCase()

  return payrolls.value.filter((item) => {
    const matchesStatus = statusFilter.value === 'ALL' || item.status === statusFilter.value

    const matchesSearch =
      !query ||
      item.employeeName.toLowerCase().includes(query) ||
      item.departmentName.toLowerCase().includes(query)

    return matchesStatus && matchesSearch
  })
})

const sum = (items, field) => items.reduce((total, item) => total + Number(item[field] || 0), 0)

const stats = computed(() => {
  const confirmed = payrolls.value.filter((item) => item.status !== 'DRAFT')

  return {
    net: sum(payrolls.value, 'netSalary'),
    paid: sum(confirmed, 'paidAmount'),
    outstanding: sum(confirmed, 'balance'),
    drafts: payrolls.value.length - confirmed.length,
  }
})

const basicSalary = computed(() => {
  if (selected.value) return Number(selected.value.basicSalary)

  const employee = employees.value.find((item) => item.id === form.value.employeeId)
  return Number(employee?.salary || 0)
})

const netPreview = computed(
  () =>
    basicSalary.value +
    Number(form.value.allowances || 0) +
    Number(form.value.bonuses || 0) -
    Number(form.value.deductions || 0),
)

const formatCurrency = (value) =>
  new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 2,
  }).format(Number(value || 0))

const formatDate = (value) =>
  value
    ? new Date(`${value}T00:00:00`).toLocaleDateString('en-PK', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
      })
    : '-'

const isPartlyPaid = (item) => item.status === 'PROCESSED' && Number(item.paidAmount) > 0

const statusClass = (item) => (isPartlyPaid(item) ? 'partial' : item.status.toLowerCase())

const statusLabel = (item) => {
  if (isPartlyPaid(item)) return 'Partially Paid'
  return { DRAFT: 'Draft', PROCESSED: 'Processed', PAID: 'Paid' }[item.status]
}

function getErrorMessage(err, fallback) {
  const data = err.response?.data
  const fieldErrors = Object.values(data?.fieldErrors || {})

  return fieldErrors.join('. ') || data?.message || fallback
}

let lastRequest = 0

async function fetchPayrolls() {
  const request = ++lastRequest
  loading.value = true

  try {
    const response = await payrollService.getAll({
      month: monthFilter.value || undefined,
      year: yearFilter.value || undefined,
    })

    // Ignore a slow reply for a period that is no longer selected
    if (request === lastRequest) payrolls.value = response.data
  } catch (err) {
    if (request === lastRequest) error.value = getErrorMessage(err, 'Unable to load payroll.')
  } finally {
    if (request === lastRequest) loading.value = false
  }
}

function closeModal() {
  modal.value = null
  selected.value = null
  error.value = ''
}

function clearAlerts() {
  error.value = ''
  success.value = ''
}

// Runs a change, reports the result and reloads the list
async function save(action, message, fallback) {
  if (saving.value) return false

  clearAlerts()
  saving.value = true

  try {
    const response = await action()
    await fetchPayrolls()
    success.value = typeof message === 'function' ? message(response.data) : message
    return true
  } catch (err) {
    error.value = getErrorMessage(err, fallback)
    return false
  } finally {
    saving.value = false
  }
}

function generatePayroll() {
  const period = { month: monthFilter.value, year: yearFilter.value }

  return save(
    () => payrollService.generate(period),
    ({ created }) =>
      created
        ? `Created ${created} payroll draft${created === 1 ? '' : 's'} for ${periodLabel(period)}.`
        : `Everyone eligible already has payroll for ${periodLabel(period)}.`,
    'Unable to generate payroll.',
  )
}

async function openCreate() {
  clearAlerts()

  try {
    employees.value = (await payrollService.getEmployees()).data
  } catch (err) {
    error.value = getErrorMessage(err, 'Unable to load employees.')
    return
  }

  selected.value = null
  form.value = {
    employeeId: '',
    month: monthFilter.value || now.getMonth() + 1,
    year: yearFilter.value || currentYear,
    allowances: 0,
    bonuses: 0,
    deductions: 0,
    notes: '',
  }
  modal.value = 'form'
}

function openEdit(item) {
  clearAlerts()
  selected.value = item
  form.value = {
    allowances: item.allowances,
    bonuses: item.bonuses,
    deductions: item.deductions,
    notes: item.notes || '',
  }
  modal.value = 'form'
}

async function saveForm() {
  if (netPreview.value < 0) {
    error.value = 'Deductions cannot exceed the total salary.'
    return
  }

  const amounts = {
    allowances: Number(form.value.allowances || 0),
    bonuses: Number(form.value.bonuses || 0),
    deductions: Number(form.value.deductions || 0),
    notes: form.value.notes,
  }

  const editing = selected.value

  const saved = await save(
    () =>
      editing
        ? payrollService.update(editing.id, amounts)
        : payrollService.create({
            ...amounts,
            employeeId: form.value.employeeId,
            month: form.value.month,
            year: form.value.year,
          }),
    editing ? 'Payroll updated.' : 'Payroll draft created.',
    'Unable to save payroll.',
  )

  if (saved) closeModal()
}

function processPayroll(item) {
  return save(
    () => payrollService.process(item.id),
    `Payroll for ${item.employeeName} is ready to be paid.`,
    'Unable to process payroll.',
  )
}

function reopenPayroll(item) {
  return save(
    () => payrollService.reopen(item.id),
    `Payroll for ${item.employeeName} is a draft again.`,
    'Unable to reopen payroll.',
  )
}

function deletePayroll(item) {
  if (!window.confirm(`Delete the ${periodLabel(item)} draft for ${item.employeeName}?`)) return

  return save(
    () => payrollService.remove(item.id),
    'Payroll draft deleted.',
    'Unable to delete payroll.',
  )
}

function openPayment(item) {
  clearAlerts()
  selected.value = item
  paymentForm.value = {
    amount: item.balance,
    paymentDate: today,
    paymentMethod: 'Bank Transfer',
    referenceNumber: '',
  }
  modal.value = 'payment'
}

async function savePayment() {
  const saved = await save(
    () => payrollService.addPayment(selected.value.id, paymentForm.value),
    'Salary payment recorded.',
    'Unable to record payment.',
  )

  if (saved) closeModal()
}

async function openDetails(item) {
  clearAlerts()

  try {
    selected.value = (await payrollService.getById(item.id)).data
    modal.value = 'details'
  } catch (err) {
    error.value = getErrorMessage(err, 'Unable to load payroll details.')
  }
}

async function downloadPayslip(item) {
  clearAlerts()
  busyId.value = item.id

  try {
    const response = await payrollService.downloadPayslip(item.id)
    const url = window.URL.createObjectURL(response.data)
    const link = document.createElement('a')

    link.href = url
    link.download = `payslip-${item.employeeName.replace(/\s+/g, '-')}-${item.year}-${String(item.month).padStart(2, '0')}.pdf`
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
  } catch {
    error.value = 'Unable to download the payslip.'
  } finally {
    busyId.value = null
  }
}

watch([monthFilter, yearFilter], () => {
  clearAlerts()
  fetchPayrolls()
})

onMounted(fetchPayrolls)

const paging = useTable(filteredPayrolls, {
  name: 'employeeName',
  period: (row) => row.year * 12 + row.month,
  basic: (row) => Number(row.basicSalary),
  additions: (row) => Number(row.allowances) + Number(row.bonuses),
  deductions: (row) => Number(row.deductions),
  net: (row) => Number(row.netSalary),
  balance: (row) => Number(row.balance),
  status: (row) => statusLabel(row),
})
</script>

<template>
  <div class="payroll-page">
    <div class="page-header">
      <div>
        <div class="breadcrumb">Finance / Payroll</div>
        <h1>Payroll Management</h1>
        <p>Prepare monthly salaries, record payments and download payslips.</p>
      </div>

      <div class="header-actions">
        <button class="secondary-btn" @click="openCreate">
          <Plus :size="18" />
          Add Employee Payroll
        </button>

        <button
          class="primary-btn"
          :disabled="saving || !canGenerate"
          :title="canGenerate ? '' : 'Select a month and year first'"
          @click="generatePayroll"
        >
          <CalendarPlus :size="18" />
          Generate Month
        </button>
      </div>
    </div>

    <div v-if="error && !modal" class="alert alert-error">
      <AlertCircle :size="18" />
      <span>{{ error }}</span>
      <button aria-label="Dismiss" @click="error = ''"><X :size="16" /></button>
    </div>

    <div v-if="success" class="alert alert-success">
      <CheckCircle2 :size="18" />
      <span>{{ success }}</span>
      <button aria-label="Dismiss" @click="success = ''"><X :size="16" /></button>
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon blue"><Banknote :size="21" /></div>
        <div class="stat-content">
          <span>Total Net Salary</span>
          <strong>{{ formatCurrency(stats.net) }}</strong>
          <small>Including drafts</small>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon green"><Wallet :size="21" /></div>
        <div class="stat-content">
          <span>Paid</span>
          <strong>{{ formatCurrency(stats.paid) }}</strong>
          <small>Salary payments made</small>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon orange"><Clock :size="21" /></div>
        <div class="stat-content">
          <span>Outstanding</span>
          <strong>{{ formatCurrency(stats.outstanding) }}</strong>
          <small>Processed, still to pay</small>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon purple"><Pencil :size="21" /></div>
        <div class="stat-content">
          <span>Drafts</span>
          <strong>{{ stats.drafts }}</strong>
          <small>Waiting to be processed</small>
        </div>
      </div>
    </div>

    <section class="content-card">
      <div class="section-header">
        <div>
          <h2>Payroll Records</h2>
          <p>Choose "All months" and "All years" to see the full history.</p>
        </div>

        <button class="icon-btn" title="Refresh payroll" @click="fetchPayrolls">
          <RefreshCw :size="17" />
        </button>
      </div>

      <div class="toolbar">
        <div class="search-box">
          <Search :size="18" />
          <input v-model="searchQuery" type="text" placeholder="Search employee or department..." />
        </div>

        <select v-model="monthFilter" class="filter-select" aria-label="Month">
          <option value="">All months</option>
          <option v-for="(name, index) in months" :key="name" :value="index + 1">{{ name }}</option>
        </select>

        <select v-model="yearFilter" class="filter-select" aria-label="Year">
          <option value="">All years</option>
          <option v-for="year in years" :key="year" :value="year">{{ year }}</option>
        </select>

        <select v-model="statusFilter" class="filter-select" aria-label="Status">
          <option value="ALL">All Statuses</option>
          <option value="DRAFT">Draft</option>
          <option value="PROCESSED">Processed</option>
          <option value="PAID">Paid</option>
        </select>
      </div>

      <div v-if="loading && !payrolls.length" class="loading-state">
        <RefreshCw :size="22" class="spin" />
        <span>Loading payroll...</span>
      </div>

      <div v-else-if="!filteredPayrolls.length" class="empty-state">
        <div class="empty-icon"><Banknote :size="30" /></div>
        <h3>No payroll found</h3>
        <p>
          {{
            payrolls.length
              ? 'Try changing your search or status filter.'
              : 'Select a month and year, then click "Generate Month".'
          }}
        </p>
      </div>

      <div v-else class="table-wrapper">
        <table class="payroll-table">
          <thead>
            <tr>
              <SortHeader :table="paging" column="name">Employee</SortHeader>
              <SortHeader :table="paging" column="period">Period</SortHeader>
              <SortHeader :table="paging" column="basic">Basic Salary</SortHeader>
              <SortHeader :table="paging" column="additions">Additions</SortHeader>
              <SortHeader :table="paging" column="deductions">Deductions</SortHeader>
              <SortHeader :table="paging" column="net">Net Salary</SortHeader>
              <SortHeader :table="paging" column="balance">Balance</SortHeader>
              <SortHeader :table="paging" column="status">Status</SortHeader>
              <th>Actions</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="item in paging.rows" :key="item.id">
              <td class="employee-cell">
                <strong>{{ item.employeeName }}</strong>
                <small>{{ item.departmentName }}</small>
              </td>
              <td>{{ periodLabel(item) }}</td>
              <td>{{ formatCurrency(item.basicSalary) }}</td>
              <td>{{ formatCurrency(Number(item.allowances) + Number(item.bonuses)) }}</td>
              <td>{{ formatCurrency(item.deductions) }}</td>
              <td class="amount-cell">{{ formatCurrency(item.netSalary) }}</td>
              <td class="balance-amount">{{ formatCurrency(item.balance) }}</td>
              <td>
                <span class="status-badge" :class="statusClass(item)">
                  <span class="status-dot"></span>
                  {{ statusLabel(item) }}
                </span>
              </td>
              <td>
                <div class="action-buttons">
                  <button class="table-action" title="View details" @click="openDetails(item)">
                    <Eye :size="17" />
                  </button>

                  <template v-if="item.status === 'DRAFT'">
                    <button class="table-action" title="Edit" @click="openEdit(item)">
                      <Pencil :size="16" />
                    </button>
                    <button
                      class="table-action payment-action"
                      title="Process"
                      :disabled="saving"
                      @click="processPayroll(item)"
                    >
                      <CheckCircle2 :size="17" />
                    </button>
                    <button
                      class="table-action danger-action"
                      title="Delete draft"
                      :disabled="saving"
                      @click="deletePayroll(item)"
                    >
                      <Trash2 :size="16" />
                    </button>
                  </template>

                  <template v-else>
                    <button
                      v-if="item.status === 'PROCESSED'"
                      class="table-action payment-action"
                      title="Record payment"
                      @click="openPayment(item)"
                    >
                      <CreditCard :size="17" />
                    </button>
                    <button
                      v-if="Number(item.paidAmount) === 0"
                      class="table-action"
                      title="Back to draft"
                      :disabled="saving"
                      @click="reopenPayroll(item)"
                    >
                      <Undo2 :size="16" />
                    </button>
                    <button
                      class="table-action"
                      title="Download payslip"
                      :disabled="busyId === item.id"
                      @click="downloadPayslip(item)"
                    >
                      <Download :size="17" />
                    </button>
                  </template>
                </div>
              </td>
            </tr>
          </tbody>
        </table>

        <div class="table-footer">
          {{ filteredPayrolls.length }} of {{ payrolls.length }} records match
        </div>
      </div>

      <TablePager :table="paging" />
    </section>

    <!-- Create / Edit -->
    <div v-if="modal === 'form'" class="modal-overlay" @click.self="closeModal">
      <section class="modal-card">
        <div class="modal-header">
          <div>
            <h2>{{ selected ? 'Edit Payroll' : 'Add Employee Payroll' }}</h2>
            <p>
              {{
                selected
                  ? `${selected.employeeName}, ${periodLabel(selected)}`
                  : 'Creates a draft you can still change.'
              }}
            </p>
          </div>
          <button class="close-btn" aria-label="Close" @click="closeModal"><X :size="20" /></button>
        </div>

        <form @submit.prevent="saveForm">
          <template v-if="!selected">
            <div class="form-group">
              <label for="payroll-employee">Employee *</label>
              <select id="payroll-employee" v-model="form.employeeId" required>
                <option value="" disabled>Select employee</option>
                <option v-for="employee in employees" :key="employee.id" :value="employee.id">
                  {{ employee.name }} ({{ employee.department }})
                </option>
              </select>
            </div>

            <div class="form-grid">
              <div class="form-group">
                <label for="payroll-month">Month *</label>
                <select id="payroll-month" v-model="form.month" required>
                  <option v-for="(name, index) in months" :key="name" :value="index + 1">
                    {{ name }}
                  </option>
                </select>
              </div>
              <div class="form-group">
                <label for="payroll-year">Year *</label>
                <select id="payroll-year" v-model="form.year" required>
                  <option v-for="year in years" :key="year" :value="year">{{ year }}</option>
                </select>
              </div>
            </div>
          </template>

          <div class="form-grid">
            <div class="form-group">
              <label for="payroll-allowances">Allowances (PKR)</label>
              <input
                id="payroll-allowances"
                v-model="form.allowances"
                type="number"
                min="0"
                step="0.01"
              />
            </div>
            <div class="form-group">
              <label for="payroll-bonuses">Bonuses (PKR)</label>
              <input
                id="payroll-bonuses"
                v-model="form.bonuses"
                type="number"
                min="0"
                step="0.01"
              />
            </div>
            <div class="form-group">
              <label for="payroll-deductions">Deductions (PKR)</label>
              <input
                id="payroll-deductions"
                v-model="form.deductions"
                type="number"
                min="0"
                step="0.01"
              />
            </div>
          </div>

          <div class="form-group">
            <label for="payroll-notes">Notes</label>
            <textarea id="payroll-notes" v-model="form.notes" rows="2" maxlength="500"></textarea>
          </div>

          <div class="salary-preview">
            <div>
              <span>Basic Salary</span>
              <strong>{{ formatCurrency(basicSalary) }}</strong>
            </div>
            <div>
              <span>Net Salary</span>
              <strong>{{ formatCurrency(netPreview) }}</strong>
            </div>
          </div>

          <div v-if="error" class="modal-error">{{ error }}</div>

          <div class="modal-footer">
            <button type="button" class="secondary-btn" @click="closeModal">Cancel</button>
            <button type="submit" class="primary-btn" :disabled="saving">
              {{ saving ? 'Saving...' : 'Save Draft' }}
            </button>
          </div>
        </form>
      </section>
    </div>

    <!-- Payment -->
    <div v-if="modal === 'payment'" class="modal-overlay" @click.self="closeModal">
      <section class="modal-card payment-modal">
        <div class="modal-header">
          <div>
            <h2>Record Salary Payment</h2>
            <p>{{ selected.employeeName }}, {{ periodLabel(selected) }}</p>
          </div>
          <button class="close-btn" aria-label="Close" @click="closeModal"><X :size="20" /></button>
        </div>

        <div class="payment-summary">
          <div>
            <span>Net Salary</span>
            <strong>{{ formatCurrency(selected.netSalary) }}</strong>
          </div>
          <div>
            <span>Already Paid</span>
            <strong>{{ formatCurrency(selected.paidAmount) }}</strong>
          </div>
          <div class="remaining">
            <span>Outstanding</span>
            <strong>{{ formatCurrency(selected.balance) }}</strong>
          </div>
        </div>

        <form @submit.prevent="savePayment">
          <div class="form-group">
            <label for="payment-amount">Payment Amount (PKR) *</label>
            <input
              id="payment-amount"
              v-model="paymentForm.amount"
              type="number"
              min="0.01"
              :max="selected.balance"
              step="0.01"
              required
            />
          </div>

          <div class="form-grid">
            <div class="form-group">
              <label for="payment-date">Payment Date *</label>
              <input id="payment-date" v-model="paymentForm.paymentDate" type="date" required />
            </div>
            <div class="form-group">
              <label for="payment-method">Payment Method *</label>
              <select id="payment-method" v-model="paymentForm.paymentMethod" required>
                <option v-for="method in paymentMethods" :key="method">{{ method }}</option>
              </select>
            </div>
          </div>

          <div class="form-group">
            <label for="payment-reference">Reference Number</label>
            <input
              id="payment-reference"
              v-model="paymentForm.referenceNumber"
              type="text"
              maxlength="100"
              placeholder="Transaction or cheque reference"
            />
          </div>

          <div v-if="error" class="modal-error">{{ error }}</div>

          <div class="modal-footer">
            <button type="button" class="secondary-btn" @click="closeModal">Cancel</button>
            <button type="submit" class="primary-btn" :disabled="saving">
              <CreditCard :size="17" />
              {{ saving ? 'Saving...' : 'Record Payment' }}
            </button>
          </div>
        </form>
      </section>
    </div>

    <!-- Details -->
    <div v-if="modal === 'details'" class="modal-overlay" @click.self="closeModal">
      <section class="modal-card details-modal">
        <div class="modal-header">
          <div>
            <h2>Payroll Details</h2>
            <p>{{ periodLabel(selected) }}</p>
          </div>
          <button class="close-btn" aria-label="Close" @click="closeModal"><X :size="20" /></button>
        </div>

        <div class="details-top">
          <div>
            <span>Employee</span>
            <strong>{{ selected.employeeName }}</strong>
          </div>
          <div>
            <span>Status</span>
            <strong>
              <span class="status-badge" :class="statusClass(selected)">
                <span class="status-dot"></span>
                {{ statusLabel(selected) }}
              </span>
            </strong>
          </div>
          <div>
            <span>Department</span>
            <strong>{{ selected.departmentName }}</strong>
          </div>
          <div v-if="selected.notes">
            <span>Notes</span>
            <strong>{{ selected.notes }}</strong>
          </div>
        </div>

        <div class="details-totals">
          <div>
            <span>Basic Salary</span>
            <strong>{{ formatCurrency(selected.basicSalary) }}</strong>
          </div>
          <div>
            <span>Allowances</span>
            <strong>{{ formatCurrency(selected.allowances) }}</strong>
          </div>
          <div>
            <span>Bonuses</span>
            <strong>{{ formatCurrency(selected.bonuses) }}</strong>
          </div>
          <div>
            <span>Deductions</span>
            <strong>- {{ formatCurrency(selected.deductions) }}</strong>
          </div>
          <div>
            <span>Net Salary</span>
            <strong>{{ formatCurrency(selected.netSalary) }}</strong>
          </div>
          <div>
            <span>Paid</span>
            <strong class="green-text">{{ formatCurrency(selected.paidAmount) }}</strong>
          </div>
          <div class="balance-row">
            <span>Outstanding</span>
            <strong>{{ formatCurrency(selected.balance) }}</strong>
          </div>
        </div>

        <h3 class="detail-section-title">Payment History</h3>

        <div v-if="selected.payments.length" class="payment-history">
          <div v-for="payment in selected.payments" :key="payment.id" class="payment-history-item">
            <div class="payment-history-icon"><CircleDollarSign :size="19" /></div>
            <div class="payment-history-info">
              <strong>{{ formatCurrency(payment.amount) }}</strong>
              <span>{{ payment.paymentMethod }} · {{ formatDate(payment.paymentDate) }}</span>
              <small v-if="payment.referenceNumber">Ref: {{ payment.referenceNumber }}</small>
            </div>
          </div>
        </div>

        <div v-else class="no-payments">No payments recorded yet.</div>

        <div v-if="error" class="modal-error">{{ error }}</div>

        <div v-if="selected.status !== 'DRAFT'" class="modal-footer details-actions">
          <button
            class="secondary-btn"
            :disabled="busyId === selected.id"
            @click="downloadPayslip(selected)"
          >
            <Download :size="17" />
            Download Payslip
          </button>
          <button
            v-if="selected.status === 'PROCESSED'"
            class="primary-btn"
            @click="openPayment(selected)"
          >
            <CreditCard :size="17" />
            Record Payment
          </button>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.payroll-page {
  padding: 28px;
  max-width: 1600px;
  margin: 0 auto;
  color: #172033;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 25px;
}

.breadcrumb {
  color: #7b879b;
  font-size: 12px;
  margin-bottom: 8px;
}

.page-header h1 {
  margin: 0;
  font-size: 26px;
  font-weight: 750;
  letter-spacing: -0.5px;
}

.page-header p {
  margin: 7px 0 0;
  color: #7b879b;
  font-size: 13px;
}

.primary-btn,
.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 40px;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 650;
  cursor: pointer;
  transition: 0.2s;
}

.primary-btn {
  border: 1px solid #2563eb;
  background: #2563eb;
  color: white;
}

.primary-btn:hover {
  background: #1d4ed8;
}

.primary-btn:disabled,
.secondary-btn:disabled,
.table-action:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.secondary-btn {
  background: white;
  color: #344054;
  border: 1px solid #dce2eb;
}

.secondary-btn:hover {
  background: #f8fafc;
}

.alert {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 15px;
  border-radius: 8px;
  margin-bottom: 16px;
  font-size: 13px;
}

.alert span {
  flex: 1;
}

.alert button {
  border: none;
  background: transparent;
  cursor: pointer;
  color: inherit;
}

.alert-error {
  color: #b42318;
  background: #fef3f2;
  border: 1px solid #fecdca;
}

.alert-success {
  color: #067647;
  background: #ecfdf3;
  border: 1px solid #abefc6;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 12px;
  padding: 19px;
  min-width: 0;
  box-shadow: 0 2px 8px rgba(16, 24, 40, 0.025);
}

.stat-icon {
  width: 45px;
  height: 45px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  flex-shrink: 0;
}

.stat-icon.blue {
  color: #2563eb;
  background: #eff6ff;
}

.stat-icon.purple {
  color: #7c3aed;
  background: #f5f3ff;
}

.stat-icon.green {
  color: #059669;
  background: #ecfdf3;
}

.stat-icon.orange {
  color: #d97706;
  background: #fffbeb;
}

.stat-content {
  min-width: 0;
}

.stat-content span,
.stat-content small {
  display: block;
  color: #7b879b;
  font-size: 12px;
}

.stat-content strong {
  display: block;
  margin: 5px 0;
  font-size: 19px;
  font-weight: 750;
  overflow-wrap: anywhere;
}

.content-card {
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 12px;
  padding: 22px;
  box-shadow: 0 2px 8px rgba(16, 24, 40, 0.025);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.section-header h2 {
  font-size: 17px;
  margin: 0;
}

.section-header p {
  font-size: 12px;
  color: #7b879b;
  margin: 5px 0 0;
}

.icon-btn {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border: 1px solid #e3e8ef;
  border-radius: 8px;
  background: white;
  color: #64748b;
  cursor: pointer;
}

.icon-btn:hover {
  background: #f8fafc;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.employee-cell strong,
.employee-cell small {
  display: block;
}

.employee-cell strong {
  color: #172033;
}

.employee-cell small {
  margin-top: 4px;
  color: #98a2b3;
}

.danger-action:hover {
  color: #b42318;
  border-color: #fecdca;
  background: #fef3f2;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 9px;
  flex: 1;
  max-width: 380px;
  height: 40px;
  border: 1px solid #dce2eb;
  border-radius: 8px;
  padding: 0 12px;
  color: #94a3b8;
}

.search-box input {
  width: 100%;
  outline: none;
  border: none;
  font-size: 13px;
  color: #172033;
  background: transparent;
}

.filter-select {
  height: 40px;
  min-width: 170px;
  padding: 0 12px;
  border: 1px solid #dce2eb;
  border-radius: 8px;
  background: white;
  color: #344054;
  font-size: 13px;
  outline: none;
}

.table-wrapper {
  width: 100%;
  overflow-x: auto;
}

.payroll-table {
  width: 100%;
  border-collapse: collapse;
  white-space: nowrap;
}

.payroll-table th {
  background: #f8fafc;
  color: #64748b;
  text-align: left;
  padding: 13px 12px;
  font-size: 11px;
  font-weight: 700;
  border-bottom: 1px solid #e8edf4;
}

.payroll-table td {
  padding: 15px 12px;
  border-bottom: 1px solid #edf0f4;
  color: #475467;
  font-size: 12px;
}

.payroll-table tbody tr:hover {
  background: #fafcff;
}

.amount-cell {
  font-weight: 700;
  color: #172033 !important;
}

.balance-amount {
  color: #d97706 !important;
  font-weight: 600;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 10px;
  font-weight: 700;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.status-badge.paid {
  color: #067647;
  background: #ecfdf3;
}

.status-badge.partial {
  color: #b54708;
  background: #fffaeb;
}

.status-badge.processed {
  color: #1d4ed8;
  background: #eff6ff;
}

.status-badge.draft {
  color: #475467;
  background: #f2f4f7;
}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 5px;
}

.table-action {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border: 1px solid #e8edf4;
  background: white;
  border-radius: 7px;
  color: #64748b;
  cursor: pointer;
}

.table-action:hover {
  color: #2563eb;
  border-color: #bfdbfe;
  background: #eff6ff;
}

.payment-action:hover {
  color: #059669;
  border-color: #a7f3d0;
  background: #ecfdf5;
}

.table-footer {
  border-top: 1px solid #edf0f4;
  margin-top: 12px;
  padding-top: 15px;
  color: #98a2b3;
  font-size: 11px;
}

.loading-state,
.empty-state {
  min-height: 220px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 10px;
  color: #94a3b8;
  text-align: center;
}

.empty-icon {
  width: 60px;
  height: 60px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  color: #2563eb;
  background: #eff6ff;
}

.empty-state h3 {
  margin: 5px 0 0;
  color: #344054;
  font-size: 16px;
}

.empty-state p {
  margin: 0 0 10px;
  font-size: 12px;
}

.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

/* Modals */
.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(15, 23, 42, 0.55);
  overflow-y: auto;
}

.modal-card {
  width: 100%;
  max-width: 570px;
  max-height: calc(100vh - 40px);
  overflow-y: auto;
  padding: 25px;
  border-radius: 14px;
  background: white;
  box-shadow: 0 20px 60px rgba(15, 23, 42, 0.2);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 15px;
  margin-bottom: 23px;
}

.modal-header h2 {
  margin: 0;
  color: #172033;
  font-size: 19px;
}

.modal-header p {
  margin: 6px 0 0;
  color: #7b879b;
  font-size: 12px;
}

.close-btn {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border: 1px solid #e8edf4;
  background: white;
  border-radius: 8px;
  color: #64748b;
  cursor: pointer;
}

.close-btn:hover {
  background: #f8fafc;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 16px;
}

.form-group label {
  color: #344054;
  font-size: 12px;
  font-weight: 650;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  min-height: 41px;
  border: 1px solid #dce2eb;
  border-radius: 8px;
  padding: 10px 12px;
  color: #172033;
  background: white;
  outline: none;
  font-family: inherit;
  font-size: 13px;
}

.form-group textarea {
  resize: vertical;
}

.form-group input:focus,
.form-group select:focus,
.form-group textarea:focus {
  border-color: #60a5fa;
  box-shadow: 0 0 0 3px #eff6ff;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.salary-preview {
  padding: 15px;
  border: 1px solid #e8edf4;
  border-radius: 9px;
  background: #f8fafc;
  margin-top: 5px;
}

.salary-preview > div,
.payment-summary > div,
.details-totals > div {
  display: flex;
  justify-content: space-between;
  gap: 15px;
  padding: 7px 0;
  font-size: 12px;
}

.salary-preview span,
.payment-summary span,
.details-totals span {
  color: #64748b;
}

.salary-preview strong,
.payment-summary strong,
.details-totals strong {
  color: #344054;
}

.modal-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}

.modal-error {
  margin-top: 12px;
  padding: 10px 12px;
  color: #b42318;
  background: #fef3f2;
  border-radius: 7px;
  font-size: 12px;
}

.payment-modal {
  max-width: 500px;
}

.payment-summary {
  padding: 13px 15px;
  border-radius: 9px;
  background: #f8fafc;
  margin-bottom: 20px;
}

.payment-summary .remaining {
  border-top: 1px solid #e2e8f0;
  margin-top: 5px;
  padding-top: 12px;
}

.remaining strong {
  color: #d97706;
}

/* Details */
.details-modal {
  max-width: 850px;
}

.details-top {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
  padding: 17px;
  background: #f8fafc;
  border-radius: 10px;
}

.details-top > div {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.details-top span {
  color: #7b879b;
  font-size: 11px;
}

.details-top strong {
  color: #172033;
  font-size: 13px;
}

.detail-section-title {
  font-size: 14px;
  margin: 22px 0 12px;
  color: #172033;
}

.details-totals {
  width: 100%;
  max-width: 350px;
  margin: 16px 0 0 auto;
}

.details-totals > div {
  border-bottom: 1px solid #edf0f4;
}

.details-totals .balance-row {
  padding-top: 12px;
  border-top: 1px solid #dce2eb;
  border-bottom: none;
  font-weight: 700;
}

.balance-row strong {
  color: #d97706;
}

.green-text {
  color: #059669 !important;
}

.payment-history {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.payment-history-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid #edf0f4;
  border-radius: 9px;
}

.payment-history-icon {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  color: #059669;
  background: #ecfdf3;
  border-radius: 9px;
}

.payment-history-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.payment-history-info strong {
  font-size: 13px;
  color: #172033;
}

.payment-history-info span,
.payment-history-info small {
  color: #7b879b;
  font-size: 11px;
}

.no-payments {
  padding: 18px;
  border: 1px dashed #dce2eb;
  border-radius: 9px;
  color: #98a2b3;
  font-size: 12px;
  text-align: center;
}

.details-actions {
  justify-content: space-between;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .payroll-page {
    padding: 16px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .stats-grid {
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .stat-card {
    padding: 13px;
    gap: 9px;
  }

  .stat-icon {
    width: 36px;
    height: 36px;
  }

  .stat-content strong {
    font-size: 15px;
  }

  .toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .search-box {
    max-width: none;
  }

  .filter-select {
    width: 100%;
  }

  .content-card {
    padding: 14px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .modal-card {
    padding: 18px;
  }

  .details-top {
    grid-template-columns: 1fr 1fr;
  }

  .details-actions {
    flex-direction: column;
  }

  .details-actions button {
    width: 100%;
  }
}

@media (max-width: 400px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
