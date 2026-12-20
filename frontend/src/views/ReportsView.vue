<script setup>
import { ref, onMounted, computed } from 'vue'
import {
  Bar,
  Doughnut
} from 'vue-chartjs'

import {
  Chart as ChartJS,
  Title,
  Tooltip,
  Legend,
  BarElement,
  CategoryScale,
  LinearScale,
  ArcElement
} from 'chart.js'

import {
  FileBarChart,
  ShoppingCart,
  DollarSign,
  TrendingUp,
  RefreshCw,
  Clock,
  CheckCircle,
  XCircle,
  LoaderCircle
} from 'lucide-vue-next'

import api from '../services/api'

ChartJS.register(
  Title,
  Tooltip,
  Legend,
  BarElement,
  CategoryScale,
  LinearScale,
  ArcElement
)

const loading = ref(false)
const error = ref('')

const summary = ref({
  totalOrders: 0,
  totalOrderValue: 0,
  totalRevenue: 0
})

const monthlyOrders = ref([])
const ordersByStatus = ref([])
const topCustomers = ref([])

const statusColors = {
  Pending: '#f59e0b',
  Processing: '#6366f1',
  Completed: '#22c55e',
  Cancelled: '#ef4444'
}

const totalStatusOrders = computed(() => {
  return ordersByStatus.value.reduce(
    (total, item) => total + Number(item.count || 0),
    0
  )
})

const statusCards = computed(() => {
  const counts = {}

  ordersByStatus.value.forEach(item => {
    counts[item.status.toLowerCase()] = Number(item.count) || 0
  })

  return [
    {
      title: 'Pending',
      value: counts.pending || 0,
      icon: Clock,
      color: 'orange'
    },
    {
      title: 'Processing',
      value: counts.processing || 0,
      icon: LoaderCircle,
      color: 'purple'
    },
    {
      title: 'Completed',
      value: counts.completed || 0,
      icon: CheckCircle,
      color: 'green'
    },
    {
      title: 'Cancelled',
      value: counts.cancelled || 0,
      icon: XCircle,
      color: 'red'
    }
  ]
})

const monthlyChartData = ref({
  labels: [],
  datasets: [
    {
      label: 'Orders',
      backgroundColor: '#6366f1',
      borderRadius: 6,
      data: []
    }
  ]
})

const statusChartData = computed(() => ({
  labels: ordersByStatus.value.map(item => item.status),
  datasets: [
    {
      data: ordersByStatus.value.map(item => Number(item.count)),
      backgroundColor: ordersByStatus.value.map(
        item => statusColors[item.status] || '#94a3b8'
      ),
      borderWidth: 0
    }
  ]
}))

const monthlyChartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      display: false
    }
  },
  scales: {
    y: {
      beginAtZero: true,
      ticks: {
        precision: 0
      }
    }
  }
}

const statusChartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      position: 'bottom'
    },
    tooltip: {
      callbacks: {
        label(context) {
          const value = context.raw || 0
          const total = totalStatusOrders.value
          const percentage = total
            ? ((value / total) * 100).toFixed(1)
            : 0

          return `${context.label}: ${value} (${percentage}%)`
        }
      }
    }
  }
}

function formatCurrency(value) {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 0
  }).format(Number(value || 0))
}

async function fetchReports() {
  loading.value = true
  error.value = ''

  try {
    const [
      summaryResponse,
      statusResponse,
      customersResponse,
      monthlyResponse
    ] = await Promise.all([
      api.get('/reports/summary'),
      api.get('/reports/orders-by-status'),
      api.get('/reports/top-customers'),
      api.get('/reports/monthly-orders')
    ])

    summary.value = summaryResponse.data
    ordersByStatus.value = statusResponse.data
    topCustomers.value = customersResponse.data
    monthlyOrders.value = monthlyResponse.data

    monthlyChartData.value = {
      labels: monthlyOrders.value.map(item => item.month),
      datasets: [
        {
          label: 'Orders',
          backgroundColor: '#6366f1',
          borderRadius: 6,
          data: monthlyOrders.value.map(item => Number(item.total))
        }
      ]
    }
  } catch (err) {
    console.error('Reports loading error:', err)
    error.value = 'Unable to load reports. Please check your backend.'
  } finally {
    loading.value = false
  }
}

/* Custom date-filtered reports and exports */

function getLocalDate(date = new Date()) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')

  return `${year}-${month}-${day}`
}

const today = getLocalDate()
const firstDayOfMonth = getLocalDate(
  new Date(new Date().getFullYear(), new Date().getMonth(), 1)
)

const reportType = ref('sales')
const reportRecords = ref([])
const reportSummary = ref({})
const reportLoading = ref(false)
const reportError = ref('')
const fromDate = ref(firstDayOfMonth)
const toDate = ref(today)

const reportColumns = computed(() => {
  if (!reportRecords.value.length) return []
  return Object.keys(reportRecords.value[0])
})

function formatColumnName(column) {
  return String(column)
    .replace(/([A-Z])/g, ' $1')
    .replace(/^./, char => char.toUpperCase())
}

async function fetchCustomReport() {
  if (fromDate.value && toDate.value && fromDate.value > toDate.value) {
    reportError.value = 'Start date cannot be after end date.'
    return
  }

  reportLoading.value = true
  reportError.value = ''

  try {
    const response = await api.get(`/reports/${reportType.value}`, {
      params: {
        from: fromDate.value || undefined,
        to: toDate.value || undefined
      }
    })

    reportRecords.value = response.data?.records || []
    reportSummary.value = response.data?.summary || {}
  } catch (err) {
    console.error('Custom report error:', err)
    reportRecords.value = []
    reportSummary.value = {}
    reportError.value =
      err.response?.data?.message || 'Unable to load selected report.'
  } finally {
    reportLoading.value = false
  }
}

async function downloadReport(format) {
  if (fromDate.value && toDate.value && fromDate.value > toDate.value) {
    reportError.value = 'Start date cannot be after end date.'
    return
  }

  try {
    reportError.value = ''

    const response = await api.get(
      `/reports/${reportType.value}/export`,
      {
        params: {
          format,
          from: fromDate.value || undefined,
          to: toDate.value || undefined
        },
        responseType: 'blob'
      }
    )

    const blob = new Blob(
      [response.data],
      {
        type: format === 'pdf'
          ? 'application/pdf'
          : 'text/csv;charset=utf-8;'
      }
    )

    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')

    link.href = url
    link.download =
      `${reportType.value}-report-${fromDate.value || 'all'}-to-${toDate.value || 'all'}.${format}`

    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)

    window.URL.revokeObjectURL(url)
  } catch (err) {
    console.error('Report download error:', err)
    reportError.value = 'Unable to download report. Please try again.'
  }
}

onMounted(fetchReports)
</script>

<template>
  <div class="reports-page">

    <!-- Page Header -->
    <div class="page-header">
      <div>
        <h1>Reports & Analytics</h1>
        <p>Monitor business performance and order analytics.</p>
      </div>

      <button
        class="refresh-btn"
        @click="fetchReports"
        :disabled="loading"
      >
        <RefreshCw :size="17" />
        {{ loading ? 'Loading...' : 'Refresh Reports' }}
      </button>
    </div>

    <!-- Main reports error -->
    <div v-if="error" class="error-message">
      {{ error }}
    </div>

    <!-- Main reports loading -->
    <div v-if="loading" class="loading">
      Loading reports...
    </div>

    <template v-else>

      <!-- Summary Cards -->
      <div class="stats-grid">

        <div class="stat-card">
          <div class="stat-icon purple">
            <ShoppingCart :size="22" />
          </div>
          <div>
            <p>Total Orders</p>
            <h2>{{ summary.totalOrders }}</h2>
          </div>
        </div>

        <div class="stat-card">
          <div class="stat-icon blue">
            <DollarSign :size="22" />
          </div>
          <div>
            <p>Total Order Value</p>
            <h2>{{ formatCurrency(summary.totalOrderValue) }}</h2>
          </div>
        </div>

        <div class="stat-card">
          <div class="stat-icon green">
            <TrendingUp :size="22" />
          </div>
          <div>
            <p>Completed Revenue</p>
            <h2>{{ formatCurrency(summary.totalRevenue) }}</h2>
          </div>
        </div>

        <div class="stat-card">
          <div class="stat-icon orange">
            <FileBarChart :size="22" />
          </div>
          <div>
            <p>Order Status Types</p>
            <h2>{{ ordersByStatus.length }}</h2>
          </div>
        </div>

      </div>

      <!-- Custom Report Generator -->
      <div class="report-generator">

        <div class="card-header">
          <div>
            <h3>Custom Business Reports</h3>
            <p>Generate and export sales, purchase and expense reports.</p>
          </div>
        </div>

        <div class="report-controls">

          <div class="filter-field">
            <label for="reportType">Report Type</label>
            <select id="reportType" v-model="reportType">
              <option value="sales">Sales Report</option>
              <option value="purchases">Purchase Report</option>
              <option value="expenses">Expense Report</option>
            </select>
          </div>

          <div class="filter-field">
            <label for="fromDate">From Date</label>
            <input
              id="fromDate"
              type="date"
              v-model="fromDate"
              :max="toDate || undefined"
            />
          </div>

          <div class="filter-field">
            <label for="toDate">To Date</label>
            <input
              id="toDate"
              type="date"
              v-model="toDate"
              :min="fromDate || undefined"
              :max="today"
            />
          </div>

          <button
            class="generate-btn"
            @click="fetchCustomReport"
            :disabled="reportLoading"
          >
            {{ reportLoading ? 'Generating...' : 'Generate Report' }}
          </button>

        </div>

        <div v-if="reportError" class="error-message">
          {{ reportError }}
        </div>

        <div class="export-actions">
          <button
            class="export-btn csv-btn"
            @click="downloadReport('csv')"
            :disabled="reportLoading"
          >
            <FileBarChart :size="17" />
            Export CSV
          </button>

          <button
            class="export-btn pdf-btn"
            @click="downloadReport('pdf')"
            :disabled="reportLoading"
          >
            <FileBarChart :size="17" />
            Export PDF
          </button>
        </div>

        <div v-if="reportLoading" class="loading">
          Generating report...
        </div>

        <template v-else>

          <div
            v-if="Object.keys(reportSummary).length"
            class="report-summary"
          >
            <div
              v-for="(value, key) in reportSummary"
              :key="key"
              class="report-summary-item"
            >
              <span>{{ formatColumnName(key) }}</span>
              <strong>{{ value }}</strong>
            </div>
          </div>

          <div class="table-wrapper report-table">
            <table v-if="reportRecords.length">
              <thead>
                <tr>
                  <th
                    v-for="column in reportColumns"
                    :key="column"
                  >
                    {{ formatColumnName(column) }}
                  </th>
                </tr>
              </thead>

              <tbody>
                <tr
                  v-for="(record, index) in reportRecords"
                  :key="record.id || index"
                >
                  <td
                    v-for="column in reportColumns"
                    :key="column"
                  >
                    {{ record[column] ?? 'N/A' }}
                  </td>
                </tr>
              </tbody>
            </table>

            <p v-else class="empty-message">
              No records available. Select a report type and generate a report.
            </p>
          </div>

        </template>

      </div>

      <!-- Order Status Summary -->
      <div class="status-section">
        <div class="section-heading">
          <div>
            <h3>Order Status Overview</h3>
            <p>Current distribution of your orders</p>
          </div>

          <div class="total-orders">
            <span>Total</span>
            <strong>{{ totalStatusOrders }}</strong>
          </div>
        </div>

        <div class="status-grid">

          <div
            v-for="status in statusCards"
            :key="status.title"
            class="status-card"
          >
            <div class="status-icon" :class="status.color">
              <component :is="status.icon" :size="21" />
            </div>

            <div>
              <p>{{ status.title }} Orders</p>
              <h2>{{ status.value }}</h2>
            </div>
          </div>

        </div>
      </div>

      <!-- Charts -->
      <div class="charts-grid">

        <div class="chart-card">
          <div class="card-header">
            <div>
              <h3>Monthly Orders</h3>
              <p>Orders received each month</p>
            </div>
          </div>

          <div class="chart-container">
            <Bar
              v-if="monthlyOrders.length"
              :data="monthlyChartData"
              :options="monthlyChartOptions"
            />
            <p v-else class="empty-message">
              No monthly order data available.
            </p>
          </div>
        </div>

        <div class="chart-card">
          <div class="card-header">
            <div>
              <h3>Orders by Status</h3>
              <p>Distribution of order statuses</p>
            </div>
          </div>

          <div class="chart-container doughnut-container">
            <Doughnut
              v-if="ordersByStatus.length"
              :data="statusChartData"
              :options="statusChartOptions"
            />
            <p v-else class="empty-message">
              No order status data available.
            </p>
          </div>
        </div>

      </div>

      <!-- Top Customers -->
      <div class="table-card">

        <div class="card-header">
          <div>
            <h3>Top Customers</h3>
            <p>Customers ranked by total order value</p>
          </div>
        </div>

        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Customer</th>
                <th>Email</th>
                <th>Total Orders</th>
                <th>Total Amount</th>
              </tr>
            </thead>

            <tbody>
              <tr
                v-for="customer in topCustomers"
                :key="customer.customerId"
              >
                <td class="customer-name">
                  {{ customer.customerName }}
                </td>
                <td>{{ customer.email }}</td>
                <td>{{ customer.totalOrders }}</td>
                <td class="amount">
                  {{ formatCurrency(customer.totalAmount) }}
                </td>
              </tr>

              <tr v-if="topCustomers.length === 0">
                <td colspan="4" class="empty-message">
                  No customer order data available.
                </td>
              </tr>
            </tbody>
          </table>
        </div>

      </div>

    </template>

  </div>
</template>

<style scoped>
.reports-page {
  padding: 24px;
  color: #1e293b;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 28px;
}

.page-header h1 {
  font-size: 26px;
  font-weight: 700;
  margin: 0 0 6px;
}

.page-header p,
.card-header p,
.section-heading p {
  color: #64748b;
  font-size: 14px;
  margin: 0;
}

.refresh-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  background: #4f46e5;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
}

.refresh-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  margin-bottom: 24px;
}

.stat-card,
.status-card {
  display: flex;
  align-items: center;
  gap: 16px;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 20px;
  min-width: 0;
}

.stat-icon,
.status-icon {
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  flex-shrink: 0;
}

.purple {
  color: #6366f1;
  background: #eef2ff;
}

.blue {
  color: #0284c7;
  background: #e0f2fe;
}

.green {
  color: #16a34a;
  background: #dcfce7;
}

.orange {
  color: #d97706;
  background: #fef3c7;
}

.red {
  color: #dc2626;
  background: #fee2e2;
}

.stat-card p,
.status-card p {
  color: #64748b;
  font-size: 13px;
  margin: 0 0 8px;
}

.stat-card h2,
.status-card h2 {
  font-size: 21px;
  margin: 0;
  font-weight: 700;
  overflow-wrap: anywhere;
}

/* Custom Report Generator */
.report-generator {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 22px;
  margin-bottom: 24px;
}

.report-controls {
  display: grid;
  grid-template-columns: 1.2fr 1fr 1fr auto;
  gap: 14px;
  align-items: end;
  margin-bottom: 18px;
}

.filter-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.filter-field label {
  color: #475569;
  font-size: 13px;
  font-weight: 600;
}

.filter-field input,
.filter-field select {
  width: 100%;
  min-width: 0;
  box-sizing: border-box;
  padding: 11px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  color: #334155;
  background: white;
  font-size: 14px;
}

.generate-btn,
.export-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 11px 16px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
}

.generate-btn {
  background: #4f46e5;
  color: white;
}

.export-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-bottom: 20px;
}

.csv-btn {
  background: #dcfce7;
  color: #15803d;
}

.pdf-btn {
  background: #fee2e2;
  color: #b91c1c;
}

.generate-btn:disabled,
.export-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.report-summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 12px;
  margin-bottom: 20px;
}

.report-summary-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 15px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 9px;
}

.report-summary-item span {
  color: #64748b;
  font-size: 13px;
}

.report-summary-item strong {
  color: #1e293b;
  font-size: 18px;
  overflow-wrap: anywhere;
}

.report-table {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

/* Order Status Overview */
.status-section {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 22px;
  margin-bottom: 24px;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.section-heading h3 {
  font-size: 17px;
  margin: 0 0 6px;
}

.total-orders {
  display: flex;
  flex-direction: column;
  align-items: center;
  background: #eef2ff;
  color: #4338ca;
  padding: 8px 18px;
  border-radius: 9px;
}

.total-orders span {
  font-size: 11px;
}

.total-orders strong {
  font-size: 20px;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.status-card {
  padding: 16px;
  background: #fafbff;
}

.status-icon {
  width: 42px;
  height: 42px;
}

.status-card p {
  font-size: 12px;
}

.charts-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 20px;
  margin-bottom: 24px;
}

.chart-card,
.table-card {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 22px;
  min-width: 0;
}

.card-header {
  margin-bottom: 22px;
}

.card-header h3 {
  font-size: 17px;
  margin: 0 0 6px;
  font-weight: 650;
}

.chart-container {
  height: 280px;
  position: relative;
}

.doughnut-container {
  max-width: 380px;
  margin: auto;
}

.table-wrapper {
  width: 100%;
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

th {
  color: #64748b;
  font-size: 13px;
  font-weight: 600;
  background: #f8fafc;
}

th,
td {
  padding: 14px 16px;
  border-bottom: 1px solid #e2e8f0;
  white-space: nowrap;
}

td {
  font-size: 14px;
  color: #475569;
}

.customer-name {
  color: #1e293b;
  font-weight: 600;
}

.amount {
  color: #15803d;
  font-weight: 600;
}

.loading,
.empty-message {
  text-align: center;
  color: #64748b;
  padding: 30px;
}

.error-message {
  background: #fee2e2;
  color: #b91c1c;
  padding: 14px;
  border-radius: 8px;
  margin-bottom: 20px;
}

@media (max-width: 1100px) {
  .stats-grid,
  .status-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .report-controls {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 750px) {
  .charts-grid {
    grid-template-columns: 1fr;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }
}

@media (max-width: 480px) {
  .reports-page {
    padding: 14px;
  }

  .stats-grid,
  .status-grid,
  .report-controls {
    grid-template-columns: 1fr;
  }

  .export-actions {
    flex-direction: column;
  }

  .export-btn {
    width: 100%;
  }
}
</style>
