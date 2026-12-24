<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  AlertTriangle,
  ArrowDownLeft,
  ArrowUpRight,
  Banknote,
  Landmark,
  Plus,
  Receipt,
  RefreshCw,
  Trash2,
  TrendingUp,
  Truck,
  Users,
  Wallet,
  X,
} from 'lucide-vue-next'
import { Bar } from 'vue-chartjs'
import {
  BarElement,
  CategoryScale,
  Chart as ChartJS,
  Legend,
  LinearScale,
  Tooltip,
} from 'chart.js'

import accountingService from '../services/accountingService'

ChartJS.register(CategoryScale, LinearScale, BarElement, Tooltip, Legend)

// Types a person can add by hand
const TRANSACTION_TYPES = {
  OPENING_BALANCE: 'Opening balance (in)',
  OWNER_INVESTMENT: 'Owner investment (in)',
  LOAN_RECEIVED: 'Loan received (in)',
  OTHER_INCOME: 'Other income (in)',
  OWNER_WITHDRAWAL: 'Owner withdrawal (out)',
  LOAN_REPAYMENT: 'Loan repayment (out)',
  TAX_PAYMENT: 'Tax paid to government (out)',
}

const SOURCE_LABELS = {
  CUSTOMER_PAYMENT: 'Customer payment',
  CUSTOMER_REFUND: 'Customer refund',
  SUPPLIER_PAYMENT: 'Supplier payment',
  EXPENSE: 'Expense',
  SALARY: 'Salary',
  OPENING_BALANCE: 'Opening balance',
  OWNER_INVESTMENT: 'Owner investment',
  LOAN_RECEIVED: 'Loan received',
  OTHER_INCOME: 'Other income',
  OWNER_WITHDRAWAL: 'Owner withdrawal',
  LOAN_REPAYMENT: 'Loan repayment',
  TAX_PAYMENT: 'Tax paid',
}

const PAYMENT_METHODS = [
  'Cash',
  'Bank Transfer',
  'Credit Card',
  'Debit Card',
  'Cheque',
  'Online Payment',
  'Other',
]

const PURCHASE_STATUSES = {
  ORDERED: 'Ordered',
  PARTIALLY_RECEIVED: 'Partly received',
  RECEIVED: 'Received',
  CANCELLED: 'Cancelled',
}

const tabs = [
  { id: 'overview', label: 'Overview' },
  { id: 'profit', label: 'Profit & Loss' },
  { id: 'cash', label: 'Cash Flow' },
  { id: 'receivables', label: 'Customers Owe You' },
  { id: 'payables', label: 'You Owe' },
  { id: 'tax', label: 'Sales Tax' },
]

const activeTab = ref('overview')
const reports = ref({})
const loading = ref(false)
const error = ref('')
const success = ref('')
const period = ref('month')
const range = ref(periodRange('month'))
const editor = ref(null)
const editorError = ref('')
const saving = ref(false)

const report = computed(() => reports.value[activeTab.value])
const usesPeriod = computed(() => ['profit', 'cash', 'tax'].includes(activeTab.value))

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

const formatMoney = (value) =>
  new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 2,
  }).format(Number(value || 0))

const formatDate = (value) => {
  const [year, month, day] = value.split('-').map(Number)
  return new Date(year, month - 1, day).toLocaleDateString('en-PK', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  })
}

const formatMonth = (value) => {
  const [year, month] = value.split('-').map(Number)
  return new Date(year, month - 1).toLocaleDateString('en-PK', { month: 'short', year: 'numeric' })
}

const params = () => ({ from: range.value.from || undefined, to: range.value.to || undefined })

const loaders = {
  overview: () => accountingService.getOverview(),
  profit: () => accountingService.getProfitAndLoss(params()),
  cash: () => accountingService.getCashFlow(params()),
  receivables: () => accountingService.getReceivables(),
  payables: () => accountingService.getPayables(),
  tax: () => accountingService.getTaxSummary(params()),
}

let latestRequest = 0

async function loadReport() {
  const tab = activeTab.value
  const request = ++latestRequest

  loading.value = true
  error.value = ''

  try {
    const response = await loaders[tab]()
    // Ignore an old answer when the tab or period changed meanwhile
    if (request === latestRequest) reports.value[tab] = response.data
  } catch (err) {
    if (request === latestRequest) {
      delete reports.value[tab]
      error.value = err.response?.data?.message || 'Unable to load this report. Please try again.'
    }
  } finally {
    if (request === latestRequest) loading.value = false
  }
}

function selectTab(tab) {
  activeTab.value = tab
  success.value = ''
  loadReport()
}

function selectPeriod() {
  if (period.value !== 'custom') range.value = periodRange(period.value)
  loadReport()
}

const cards = computed(() => {
  const data = report.value
  if (!data) return []

  return {
    overview: () => [
      { label: 'Net Profit This Month', value: data.netProfitThisMonth, note: `Last month: ${formatMoney(data.netProfitLastMonth)}`, icon: TrendingUp, color: 'green' },
      { label: 'Cash Balance', value: data.cashBalance, icon: Wallet, color: 'purple' },
      { label: 'Customers Owe You', value: data.receivables, note: `Overdue: ${formatMoney(data.overdueReceivables)}`, icon: ArrowDownLeft, color: 'blue' },
      { label: 'You Owe', value: data.payables, icon: ArrowUpRight, color: 'orange' },
    ],
    profit: () => [
      { label: 'Net Sales', value: data.netSales, icon: Receipt, color: 'blue' },
      { label: 'Gross Profit', value: data.grossProfit, note: data.grossMargin === null ? '' : `${data.grossMargin}% of sales`, icon: Banknote, color: 'purple' },
      { label: 'Running Costs', value: data.totalExpenses + data.salaries + data.stockLosses, icon: Wallet, color: 'orange' },
      { label: 'Net Profit', value: data.netProfit, icon: TrendingUp, color: 'green' },
    ],
    cash: () => [
      { label: 'Opening Balance', value: data.openingBalance, icon: Wallet, color: 'purple' },
      { label: 'Money In', value: data.moneyIn, icon: ArrowDownLeft, color: 'green' },
      { label: 'Money Out', value: data.moneyOut, icon: ArrowUpRight, color: 'orange' },
      { label: 'Closing Balance', value: data.closingBalance, icon: Landmark, color: 'blue' },
    ],
    receivables: () => [
      { label: 'Total Owed to You', value: data.total, icon: ArrowDownLeft, color: 'blue' },
      { label: 'Overdue', value: data.overdue, icon: AlertTriangle, color: 'orange' },
    ],
    payables: () => [
      { label: 'Suppliers', value: data.suppliers, icon: Truck, color: 'blue' },
      { label: 'Salaries', value: data.salaries, icon: Users, color: 'purple' },
      { label: 'Customer Refunds', value: data.refunds, icon: ArrowUpRight, color: 'orange' },
      { label: 'Sales Tax', value: data.salesTax, icon: Landmark, color: 'green' },
    ],
    tax: () => [
      { label: 'Taxed Sales', value: data.taxableSales, icon: Receipt, color: 'blue' },
      { label: 'Tax Charged', value: data.taxCharged, icon: ArrowDownLeft, color: 'purple' },
      { label: 'Tax Paid', value: data.taxPaid, icon: ArrowUpRight, color: 'green' },
      { label: 'Tax Owed Now', value: data.taxOwed, icon: Landmark, color: 'orange' },
    ],
  }[activeTab.value]()
})

const notices = computed(() => {
  const data = report.value
  if (!data) return []

  if (activeTab.value === 'profit') {
    // Salaries typed as an expense would be counted twice with payroll
    const salaryCategory = data.expenses.find((line) => /salar|payroll|wage/i.test(line.category))

    return [
      data.salesWithoutCost > 0 &&
        `${data.salesWithoutCost} sold item(s) have no cost price, so real profit is lower than shown. Set the cost in Stock Reports.`,
      data.salesWithEstimatedCost > 0 &&
        `${data.salesWithEstimatedCost} older sold item(s) had no saved cost, so today's average cost is used.`,
      salaryCategory &&
        data.salaries > 0 &&
        `The expense category "${salaryCategory.category}" may count salaries twice, because payroll is already included.`,
    ].filter(Boolean)
  }

  if (activeTab.value === 'receivables' && data.ordersWithoutInvoice > 0) {
    return [
      `${data.ordersWithoutInvoice} completed order(s) worth ${formatMoney(data.valueWithoutInvoice)} have no invoice yet, so they are not in this total.`,
    ]
  }

  return []
})

const chartData = computed(() => ({
  labels: report.value.months.map((item) => formatMonth(item.month)),
  datasets: [
    { label: 'Net sales', data: report.value.months.map((item) => item.netSales), backgroundColor: '#4f46e5' },
    { label: 'All costs', data: report.value.months.map((item) => item.costs), backgroundColor: '#ea580c' },
  ].map((dataset) => ({ ...dataset, borderRadius: 4, maxBarThickness: 24 })),
}))

const chartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  interaction: { mode: 'index', intersect: false },
  plugins: {
    legend: { position: 'bottom' },
    tooltip: {
      callbacks: { label: (item) => `${item.dataset.label}: ${formatMoney(item.parsed.y)}` },
    },
  },
  scales: {
    x: { grid: { display: false } },
    y: {
      beginAtZero: true,
      grid: { color: '#eef1f6' },
      ticks: {
        callback: (value) =>
          new Intl.NumberFormat('en-PK', { notation: 'compact', maximumFractionDigits: 1 }).format(value),
      },
    },
  },
}

const editorTitles = {
  supplier: 'Pay Supplier',
  refund: 'Refund Customer',
  transaction: 'Add Money In or Out',
}

function openEditor(kind, record = {}) {
  editorError.value = ''
  success.value = ''
  editor.value = {
    kind,
    id: record.purchaseId ?? record.invoiceId,
    name: record.supplierName ?? record.customerName ?? '',
    balance: record.balance,
    type: '',
    amount: record.balance ?? '',
    date: toDateInput(new Date()),
    paymentMethod: 'Cash',
    referenceNumber: '',
    description: '',
  }
}

async function saveEditor() {
  const { kind, id, balance, type, amount, date, paymentMethod, referenceNumber, description } =
    editor.value

  if (!(Number(amount) > 0)) {
    editorError.value = 'Enter an amount greater than zero.'
    return
  }
  if (kind !== 'transaction' && Number(amount) > Number(balance)) {
    editorError.value = `Amount cannot be more than ${formatMoney(balance)}.`
    return
  }
  if (!date) {
    editorError.value = 'Choose a date.'
    return
  }
  if (kind === 'transaction' && (!type || !description.trim())) {
    editorError.value = 'Choose a type and enter a description.'
    return
  }

  const payload = {
    amount: Number(amount),
    paymentMethod,
    referenceNumber: referenceNumber.trim() || null,
  }

  saving.value = true
  editorError.value = ''

  try {
    if (kind === 'supplier') {
      await accountingService.paySupplier(id, { ...payload, paymentDate: date })
      success.value = 'Supplier payment saved.'
    } else if (kind === 'refund') {
      await accountingService.refundInvoice(id, { ...payload, paymentDate: date })
      success.value = 'Refund saved.'
    } else {
      await accountingService.addTransaction({
        ...payload,
        type,
        transactionDate: date,
        description: description.trim(),
      })
      success.value = 'Transaction saved.'
    }

    editor.value = null
    await loadReport()
  } catch (err) {
    const data = err.response?.data
    editorError.value =
      Object.values(data?.fieldErrors || {})[0] || data?.message || 'Unable to save. Please try again.'
  } finally {
    saving.value = false
  }
}

async function deleteTransaction(entry) {
  if (!window.confirm(`Delete "${entry.description}" of ${formatMoney(Math.abs(entry.amount))}?`)) return

  success.value = ''

  try {
    await accountingService.deleteTransaction(entry.id)
    success.value = 'Transaction deleted.'
    await loadReport()
  } catch (err) {
    error.value = err.response?.data?.message || 'Unable to delete the transaction.'
  }
}

onMounted(loadReport)
</script>

<template>
  <div class="accounting-page">
    <div class="page-header">
      <div class="page-title">
        <div class="title-icon"><Landmark :size="23" /></div>
        <div>
          <h1>Accounting</h1>
          <p>Your real profit, your cash, and who owes what.</p>
        </div>
      </div>
      <div class="header-actions">
        <button class="btn-secondary" :disabled="loading" @click="loadReport">
          <RefreshCw :size="16" :class="{ spin: loading }" /> Refresh
        </button>
        <button class="btn-primary" @click="openEditor('transaction')">
          <Plus :size="16" /> Add Money In / Out
        </button>
      </div>
    </div>

    <div class="tabs" role="tablist">
      <button
        v-for="tab in tabs"
        :key="tab.id"
        role="tab"
        :aria-selected="activeTab === tab.id"
        :class="{ active: activeTab === tab.id }"
        @click="selectTab(tab.id)"
      >
        {{ tab.label }}
      </button>
    </div>

    <div v-if="error" class="message error"><AlertTriangle :size="17" /> {{ error }}</div>
    <div v-if="success" class="message success">{{ success }}</div>

    <div v-if="usesPeriod" class="filters">
      <label>
        Period
        <select v-model="period" @change="selectPeriod">
          <option value="month">This month</option>
          <option value="lastMonth">Last month</option>
          <option value="year">This year</option>
          <option value="lastYear">Last year</option>
          <option value="all">All time</option>
          <option value="custom">Choose dates</option>
        </select>
      </label>
      <template v-if="period === 'custom'">
        <label>From <input v-model="range.from" type="date" @change="loadReport" /></label>
        <label>To <input v-model="range.to" type="date" @change="loadReport" /></label>
      </template>
    </div>

    <div v-if="loading && !report" class="content-card empty-state">
      <RefreshCw class="spin" :size="22" /> Loading...
    </div>

    <template v-else-if="report">
      <div class="stats-grid">
        <div v-for="card in cards" :key="card.label" class="stat-card">
          <div class="stat-icon" :class="card.color"><component :is="card.icon" :size="21" /></div>
          <div>
            <p>{{ card.label }}</p>
            <h2 :class="{ negative: card.value < 0 }">{{ formatMoney(card.value) }}</h2>
            <small v-if="card.note">{{ card.note }}</small>
          </div>
        </div>
      </div>

      <div v-for="notice in notices" :key="notice" class="message warning">
        <AlertTriangle :size="17" /> {{ notice }}
      </div>

      <template v-if="activeTab === 'overview'">
        <section class="content-card chart-card">
          <h2>Sales and Costs</h2>
          <p>Last 6 months. Costs include goods sold, expenses, salaries and stock losses.</p>
          <div class="chart-box"><Bar :data="chartData" :options="chartOptions" /></div>
        </section>

        <section class="content-card">
          <h2>Monthly Result</h2>
          <div class="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Month</th>
                  <th class="number">Net Sales</th>
                  <th class="number">All Costs</th>
                  <th class="number">Net Profit</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in [...report.months].reverse()" :key="item.month">
                  <td><strong>{{ formatMonth(item.month) }}</strong></td>
                  <td class="number">{{ formatMoney(item.netSales) }}</td>
                  <td class="number">{{ formatMoney(item.costs) }}</td>
                  <td class="number" :class="{ negative: item.netProfit < 0 }">
                    <strong>{{ formatMoney(item.netProfit) }}</strong>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>

      <section v-else-if="activeTab === 'profit'" class="content-card">
        <h2>Profit and Loss</h2>
        <div class="table-wrapper">
          <table class="statement">
            <tbody>
              <tr><td>Sales (completed orders)</td><td class="number">{{ formatMoney(report.sales) }}</td></tr>
              <tr class="indent"><td>Less invoice discounts</td><td class="number">{{ formatMoney(-report.discounts) }}</td></tr>
              <tr class="total"><td>Net sales</td><td class="number">{{ formatMoney(report.netSales) }}</td></tr>
              <tr class="indent"><td>Less cost of goods sold</td><td class="number">{{ formatMoney(-report.costOfGoodsSold) }}</td></tr>
              <tr class="total"><td>Gross profit</td><td class="number">{{ formatMoney(report.grossProfit) }}</td></tr>
              <tr v-if="report.otherIncome > 0" class="indent"><td>Other income</td><td class="number">{{ formatMoney(report.otherIncome) }}</td></tr>
              <tr v-for="line in report.expenses" :key="line.category" class="indent">
                <td>{{ line.category }}</td>
                <td class="number">{{ formatMoney(-line.amount) }}</td>
              </tr>
              <tr class="indent"><td>Salaries (processed payroll)</td><td class="number">{{ formatMoney(-report.salaries) }}</td></tr>
              <tr class="indent"><td>Stock losses (damaged, lost, count differences)</td><td class="number">{{ formatMoney(-report.stockLosses) }}</td></tr>
              <tr class="result">
                <td>Net profit</td>
                <td class="number" :class="report.netProfit < 0 ? 'negative' : 'positive'">{{ formatMoney(report.netProfit) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="hint statement-note">
          Before income tax. Sales tax is not counted as income. Each month's salaries are dated on the 1st.
        </p>
      </section>

      <template v-else-if="activeTab === 'cash'">
        <section v-if="report.sources.length" class="content-card">
          <h2>Where Money Came From and Went</h2>
          <div class="table-wrapper">
            <table>
              <thead>
                <tr><th>Type</th><th class="number">Money In</th><th class="number">Money Out</th></tr>
              </thead>
              <tbody>
                <tr v-for="item in report.sources" :key="item.source">
                  <td><strong>{{ SOURCE_LABELS[item.source] }}</strong></td>
                  <td class="number">{{ item.moneyIn > 0 ? formatMoney(item.moneyIn) : '—' }}</td>
                  <td class="number">{{ item.moneyOut > 0 ? formatMoney(item.moneyOut) : '—' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="content-card">
          <h2>All Transactions</h2>
          <div v-if="!report.entries.length" class="empty-state">
            <Wallet :size="30" />
            <strong>No money moved in this period</strong>
          </div>
          <div v-else class="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Date</th><th>Type</th><th>Details</th><th>Method</th><th>Reference</th>
                  <th class="number">Amount</th><th></th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="entry in report.entries" :key="`${entry.source}-${entry.id}`">
                  <td>{{ formatDate(entry.date) }}</td>
                  <td>{{ SOURCE_LABELS[entry.source] }}</td>
                  <td class="wrap">{{ entry.description }}</td>
                  <td>{{ entry.paymentMethod }}</td>
                  <td>{{ entry.referenceNumber || '—' }}</td>
                  <td class="number">
                    <strong :class="entry.amount < 0 ? 'negative' : 'positive'">
                      {{ entry.amount > 0 ? '+' : '' }}{{ formatMoney(entry.amount) }}
                    </strong>
                  </td>
                  <td class="number">
                    <button
                      v-if="TRANSACTION_TYPES[entry.source]"
                      class="icon-btn"
                      title="Delete transaction"
                      @click="deleteTransaction(entry)"
                    >
                      <Trash2 :size="15" />
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>

      <template v-else-if="activeTab === 'receivables'">
        <section class="content-card">
          <h2>How Late Are They?</h2>
          <div class="table-wrapper">
            <table>
              <thead>
                <tr><th>Age</th><th class="number">Invoices</th><th class="number">Amount</th></tr>
              </thead>
              <tbody>
                <tr v-for="group in report.ageGroups" :key="group.label">
                  <td><strong>{{ group.label }}</strong></td>
                  <td class="number">{{ group.invoiceCount }}</td>
                  <td class="number">{{ formatMoney(group.amount) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="content-card">
          <div class="table-header">
            <h2>Unpaid Invoices</h2>
            <RouterLink to="/invoices" class="btn-secondary">Record a payment in Invoices</RouterLink>
          </div>
          <div v-if="!report.invoices.length" class="empty-state">
            <Receipt :size="30" />
            <strong>Every invoice is paid</strong>
          </div>
          <div v-else class="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Invoice</th><th>Customer</th><th>Due Date</th><th>Status</th>
                  <th class="number">Total</th><th class="number">Paid</th><th class="number">Balance</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="invoice in report.invoices" :key="invoice.invoiceId">
                  <td><strong>{{ invoice.invoiceNumber }}</strong></td>
                  <td>{{ invoice.customerName }}</td>
                  <td>{{ formatDate(invoice.dueDate) }}</td>
                  <td>
                    <span class="badge" :class="invoice.daysOverdue > 0 ? 'red' : 'green'">
                      {{ invoice.daysOverdue > 0 ? `${invoice.daysOverdue} day(s) late` : 'Not due yet' }}
                    </span>
                  </td>
                  <td class="number">{{ formatMoney(invoice.grandTotal) }}</td>
                  <td class="number">{{ formatMoney(invoice.paidAmount) }}</td>
                  <td class="number"><strong>{{ formatMoney(invoice.balance) }}</strong></td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>

      <template v-else-if="activeTab === 'payables'">
        <section class="content-card">
          <h2>Supplier Bills</h2>
          <p class="hint">You owe only for goods you have already received.</p>
          <div v-if="!report.purchases.length" class="empty-state">
            <Truck :size="30" />
            <strong>No supplier bills to pay</strong>
          </div>
          <div v-else class="table-wrapper table-gap">
            <table>
              <thead>
                <tr>
                  <th>Purchase</th><th>Supplier</th><th>Order Date</th><th>Status</th>
                  <th class="number">Goods Received</th><th class="number">Paid</th><th class="number">Balance</th><th></th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="bill in report.purchases" :key="bill.purchaseId">
                  <td><strong>#{{ bill.purchaseId }}</strong></td>
                  <td>{{ bill.supplierName }}</td>
                  <td>{{ formatDate(bill.orderDate) }}</td>
                  <td>{{ PURCHASE_STATUSES[bill.status] || bill.status }}</td>
                  <td class="number">{{ formatMoney(bill.receivedValue) }}</td>
                  <td class="number">{{ formatMoney(bill.paidAmount) }}</td>
                  <td class="number"><strong>{{ formatMoney(bill.balance) }}</strong></td>
                  <td class="number">
                    <button class="btn-secondary small" @click="openEditor('supplier', bill)">Pay</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section v-if="report.refundsDue.length" class="content-card">
          <h2>Refunds for Cancelled Orders</h2>
          <div class="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Invoice</th><th>Customer</th><th class="number">Customer Paid</th>
                  <th class="number">Refunded</th><th class="number">Balance</th><th></th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="refund in report.refundsDue" :key="refund.invoiceId">
                  <td><strong>{{ refund.invoiceNumber }}</strong></td>
                  <td>{{ refund.customerName }}</td>
                  <td class="number">{{ formatMoney(refund.paidAmount) }}</td>
                  <td class="number">{{ formatMoney(refund.refundedAmount) }}</td>
                  <td class="number"><strong>{{ formatMoney(refund.balance) }}</strong></td>
                  <td class="number">
                    <button class="btn-secondary small" @click="openEditor('refund', refund)">Refund</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>

      <section v-else class="content-card">
        <h2>Tax by Month</h2>
        <p class="hint">
          From your invoices. When you pay the government, use "Add Money In / Out" and choose "Tax paid".
        </p>
        <div v-if="!report.months.length" class="empty-state">
          <Receipt :size="30" />
          <strong>No invoices in this period</strong>
        </div>
        <div v-else class="table-wrapper table-gap">
          <table>
            <thead>
              <tr>
                <th>Month</th><th class="number">Invoices</th>
                <th class="number">Taxed Sales</th><th class="number">Tax Charged</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in report.months" :key="item.month">
                <td><strong>{{ formatMonth(item.month) }}</strong></td>
                <td class="number">{{ item.invoiceCount }}</td>
                <td class="number">{{ formatMoney(item.taxableSales) }}</td>
                <td class="number">{{ formatMoney(item.taxCharged) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>

    <div v-if="editor" class="modal-overlay" @click.self="editor = null">
      <form class="modal-card" novalidate @submit.prevent="saveEditor">
        <div class="modal-header">
          <div>
            <h2>{{ editorTitles[editor.kind] }}</h2>
            <p v-if="editor.kind !== 'transaction'">
              {{ editor.name }} · Balance {{ formatMoney(editor.balance) }}
            </p>
            <p v-else>Sales, expenses and salaries are added automatically.</p>
          </div>
          <button type="button" class="icon-btn" aria-label="Close" @click="editor = null">
            <X :size="18" />
          </button>
        </div>

        <div v-if="editorError" class="message error">{{ editorError }}</div>

        <template v-if="editor.kind === 'transaction'">
          <div class="form-group">
            <label for="transaction-type">Type *</label>
            <select id="transaction-type" v-model="editor.type">
              <option value="" disabled>Select a type</option>
              <option v-for="(label, value) in TRANSACTION_TYPES" :key="value" :value="value">
                {{ label }}
              </option>
            </select>
          </div>
          <div class="form-group">
            <label for="transaction-description">Description *</label>
            <input id="transaction-description" v-model="editor.description" maxlength="300" />
          </div>
        </template>

        <div class="form-group">
          <label for="money-amount">Amount (PKR) *</label>
          <input id="money-amount" v-model="editor.amount" type="number" min="0.01" step="0.01" />
        </div>
        <div class="form-group">
          <label for="money-date">Date *</label>
          <input id="money-date" v-model="editor.date" type="date" :max="toDateInput(new Date())" />
        </div>
        <div class="form-group">
          <label for="money-method">Payment Method *</label>
          <select id="money-method" v-model="editor.paymentMethod">
            <option v-for="method in PAYMENT_METHODS" :key="method">{{ method }}</option>
          </select>
        </div>
        <div class="form-group">
          <label for="money-reference">Reference Number</label>
          <input id="money-reference" v-model="editor.referenceNumber" maxlength="100" />
        </div>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" @click="editor = null">Cancel</button>
          <button type="submit" class="btn-primary" :disabled="saving">
            {{ saving ? 'Saving...' : 'Save' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<style scoped>
.accounting-page { padding: 4px 0 24px; color: var(--text-primary, #172033); }
.page-header, .page-title { display: flex; align-items: center; gap: 14px; }
.page-header { justify-content: space-between; margin-bottom: 20px; }
.page-header h1 { margin: 0 0 5px; font-size: 25px; }
.page-header p, .chart-card p, .modal-header p, .hint { margin: 0; color: var(--text-secondary, #8490a4); font-size: 13px; }
.title-icon, .stat-icon { display: grid; place-items: center; flex-shrink: 0; border-radius: 11px; }
.title-icon { width: 48px; height: 48px; background: #eef2ff; color: #4f46e5; }
.btn-primary, .btn-secondary { display: inline-flex; align-items: center; justify-content: center; gap: 8px; padding: 10px 15px; border: 1px solid transparent; border-radius: 9px; font-size: 13px; font-weight: 600; cursor: pointer; }
.btn-primary { background: #4f46e5; color: white; }
.btn-secondary { border-color: var(--border, #e5e7eb); background: var(--surface, white); color: var(--text-primary, #344054); }
.btn-primary:disabled, .btn-secondary:disabled { opacity: .6; cursor: not-allowed; }
.icon-btn { display: inline-grid; place-items: center; padding: 7px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; background: var(--surface, white); color: var(--text-secondary, #64748b); cursor: pointer; }
.tabs { display: flex; gap: 4px; margin-bottom: 20px; overflow-x: auto; border-bottom: 1px solid var(--border, #e5e7eb); }
.tabs button { padding: 11px 15px; border: 0; border-bottom: 2px solid transparent; background: transparent; color: var(--text-secondary, #64748b); font-size: 13px; font-weight: 600; white-space: nowrap; cursor: pointer; }
.tabs button.active { border-bottom-color: #4f46e5; color: #4f46e5; }
.filters { display: flex; flex-wrap: wrap; gap: 12px; margin-bottom: 18px; }
.filters label { display: flex; flex-direction: column; gap: 6px; color: var(--text-secondary, #64748b); font-size: 12px; font-weight: 600; }
.filters input, .filters select, .form-group input, .form-group select { box-sizing: border-box; max-width: 100%; padding: 10px 11px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; background: var(--surface, white); color: var(--text-primary, #172033); font-size: 13px; }
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; margin-bottom: 18px; }
.stat-card { display: flex; align-items: center; gap: 14px; min-width: 0; padding: 20px; border: 1px solid var(--border, #edf0f5); border-radius: 13px; background: var(--surface, white); }
.stat-icon { width: 43px; height: 43px; }
.stat-icon.purple { background: #eef2ff; color: #4f46e5; }
.stat-icon.blue { background: #eaf4ff; color: #2563eb; }
.stat-icon.orange { background: #fff4e5; color: #ea580c; }
.stat-icon.green { background: #e9f9f0; color: #16a34a; }
.stat-card p { margin: 0 0 6px; color: var(--text-secondary, #8490a4); font-size: 12px; }
.stat-card h2 { margin: 0; font-size: 20px; overflow-wrap: anywhere; }
.content-card { margin-bottom: 18px; padding: 21px; border: 1px solid var(--border, #edf0f5); border-radius: 13px; background: var(--surface, white); }
.content-card > h2, .table-header h2, .modal-header h2 { margin: 0 0 6px; font-size: 16px; }
.content-card > h2 + .table-wrapper { margin-top: 14px; }
.stat-card small { display: block; margin-top: 5px; color: var(--text-secondary, #8490a4); font-size: 11px; }
.btn-secondary.small { padding: 7px 12px; }
a.btn-secondary { text-decoration: none; }
.table-wrapper.table-gap { margin-top: 14px; }
.statement-note { margin-top: 14px; }
.chart-box { height: 260px; margin-top: 14px; }
.table-header { display: flex; align-items: center; justify-content: space-between; gap: 15px; margin-bottom: 16px; }
.table-wrapper { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; white-space: nowrap; }
th { padding: 13px 14px; background: var(--surface-muted, #f8fafc); color: var(--text-secondary, #8490a4); font-size: 11px; text-align: left; text-transform: uppercase; }
td { padding: 13px 14px; border-top: 1px solid var(--border, #edf0f5); font-size: 12px; }
td small { display: block; margin-top: 4px; color: var(--text-secondary, #8490a4); font-size: 11px; }
.number { text-align: right; font-variant-numeric: tabular-nums; }
.badge { display: inline-block; padding: 5px 9px; border-radius: 20px; background: #f1f5f9; color: #475569; font-weight: 700; }
.badge.green { background: #e9f9f0; color: #15803d; }
.badge.red { background: #feecec; color: #dc2626; }
.negative { color: #dc2626; }
.positive { color: #15803d; }
.statement td { font-size: 13px; }
.statement .indent td:first-child { padding-left: 32px; color: var(--text-secondary, #64748b); }
.statement .total td { font-weight: 700; background: var(--surface-muted, #f8fafc); }
.statement .result td { font-size: 15px; font-weight: 750; border-top: 2px solid var(--border, #d7dde7); }
.header-actions { display: flex; flex-wrap: wrap; gap: 10px; }
.wrap { white-space: normal; min-width: 180px; }
.message { display: flex; align-items: center; gap: 9px; margin-bottom: 16px; padding: 12px 15px; border-radius: 9px; font-size: 13px; }
.message.error { background: #fff1f0; color: #c62828; }
.message.success { background: #e9f9f0; color: #15803d; }
.message.warning { background: #fff8eb; color: #b45309; }
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px; min-height: 170px; color: var(--text-secondary, #8490a4); font-size: 13px; text-align: center; }
.empty-state strong { color: var(--text-primary, #172033); }
.modal-overlay { position: fixed; inset: 0; z-index: 1000; display: grid; place-items: center; padding: 16px; background: rgba(15, 23, 42, .45); }
.modal-card { width: 100%; max-width: 430px; max-height: calc(100vh - 32px); overflow-y: auto; box-sizing: border-box; padding: 22px; border-radius: 14px; background: var(--surface, white); }
.modal-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; margin-bottom: 18px; }
.form-group { display: flex; flex-direction: column; gap: 7px; margin-bottom: 15px; }
.form-group label { font-size: 12px; font-weight: 600; }
.modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 20px; }
.spin { animation: spin 1s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
@media (max-width: 1000px) { .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 700px) {
  .page-header, .table-header { align-items: stretch; flex-direction: column; }
  .stats-grid { grid-template-columns: 1fr; }
}
</style>
