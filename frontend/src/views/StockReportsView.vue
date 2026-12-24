<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  AlertTriangle,
  Banknote,
  Boxes,
  ClipboardList,
  Download,
  PackageX,
  Pencil,
  RefreshCw,
  Search,
  ShoppingCart,
  Tag,
  TrendingUp,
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

import inventoryService from '../services/inventoryService'
import productService from '../services/productService'
import { useAuth } from '../stores/auth'
import { ADJUSTMENT_CATEGORIES, MOVEMENT_TYPES } from '../utils/inventoryLabels'

ChartJS.register(CategoryScale, LinearScale, BarElement, Tooltip, Legend)

const STATUS_LABELS = {
  OUT_OF_STOCK: 'Out of stock',
  RUNNING_OUT: 'Running out',
  HEALTHY: 'Healthy',
  OVERSTOCKED: 'Overstocked',
  NOT_SELLING: 'Not selling',
  NEW: 'New',
}

const { isAdmin } = useAuth()

const tabs = computed(() => [
  { id: 'valuation', label: 'Stock Value' },
  { id: 'movements', label: 'Movements' },
  { id: 'reorder', label: 'Reorder' },
  { id: 'analytics', label: 'Analytics' },
  ...(isAdmin.value ? [{ id: 'audit', label: 'Adjustment Audit' }] : []),
])

const activeTab = ref('valuation')
const reports = ref({})
const products = ref([])
const loading = ref(false)
const downloading = ref(false)
const error = ref('')
const success = ref('')
const search = ref('')

const filters = ref({ from: firstDayOfMonth(), to: toDateInput(new Date()), type: '', productId: '' })
const analyticsDays = ref(90)

const editor = ref(null)
const editorError = ref('')
const saving = ref(false)

const report = computed(() => reports.value[activeTab.value])

function toDateInput(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${String(date.getDate()).padStart(2, '0')}`
}

function firstDayOfMonth() {
  const today = new Date()
  return toDateInput(new Date(today.getFullYear(), today.getMonth(), 1))
}

const formatMoney = (value) =>
  value === null || value === undefined
    ? '—'
    : new Intl.NumberFormat('en-PK', {
        style: 'currency',
        currency: 'PKR',
        maximumFractionDigits: 2,
      }).format(Number(value))

const formatNumber = (value) => Number(value || 0).toLocaleString('en-PK')
const formatDateTime = (value) => (value ? new Date(value).toLocaleString() : '—')
const formatDate = (value) => (value ? new Date(value).toLocaleDateString() : 'Never')

const dateParams = () => ({
  from: filters.value.from || undefined,
  to: filters.value.to || undefined,
})

const movementParams = () => ({
  ...dateParams(),
  type: filters.value.type || undefined,
  productId: filters.value.productId || undefined,
})

const loaders = {
  valuation: () => inventoryService.getValuation(),
  movements: () => inventoryService.getMovementReport(movementParams()),
  reorder: () => inventoryService.getReorderSuggestions(),
  analytics: () => inventoryService.getAnalytics(analyticsDays.value),
  audit: () => inventoryService.getAdjustmentAudit(dateParams()),
}

let latestRequest = 0

async function loadReport() {
  const tab = activeTab.value
  const request = ++latestRequest

  loading.value = true
  error.value = ''

  try {
    const response = await loaders[tab]()
    // Ignore an old answer when the tab or filter changed meanwhile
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
  search.value = ''
  success.value = ''
  loadReport()
}

async function loadProducts() {
  try {
    products.value = (await productService.getAll()).data
  } catch (err) {
    console.error('Failed to load products:', err)
  }
}

const allRows = computed(() => {
  if (!report.value) return []

  return {
    valuation: () => report.value.items,
    movements: () => report.value.movements,
    reorder: () => report.value,
    analytics: () => report.value.products,
    audit: () => report.value.adjustments,
  }[activeTab.value]()
})

const rows = computed(() => {
  const query = search.value.trim().toLowerCase()
  if (!query) return allRows.value

  return allRows.value.filter((row) =>
    [row.name, row.productName, row.sku, row.category, row.reason, row.performedBy, row.supplierName]
      .filter(Boolean)
      .some((value) => value.toLowerCase().includes(query)),
  )
})

const cards = computed(() => {
  const data = report.value
  if (!data) return []

  const sum = (key) => data.reduce((total, row) => total + Number(row[key] || 0), 0)

  return {
    valuation: () => [
      { label: 'Stock Value (Cost)', value: formatMoney(data.costValue), icon: Banknote, color: 'purple' },
      { label: 'Stock Value (Selling)', value: formatMoney(data.retailValue), icon: Tag, color: 'blue' },
      { label: 'Possible Profit', value: formatMoney(data.potentialProfit), icon: TrendingUp, color: 'green' },
      { label: 'Products Without Cost', value: data.productsWithoutCost, icon: AlertTriangle, color: 'orange' },
    ],
    movements: () => [
      { label: 'Movements', value: formatNumber(data.movementCount), icon: ClipboardList, color: 'purple' },
      { label: 'Units In', value: formatNumber(data.unitsIn), icon: Boxes, color: 'green' },
      { label: 'Units Out', value: formatNumber(data.unitsOut), icon: PackageX, color: 'orange' },
      { label: 'Net Change', value: formatNumber(data.netChange), icon: TrendingUp, color: 'blue' },
    ],
    reorder: () => [
      { label: 'Low Stock Products', value: data.length, icon: AlertTriangle, color: 'orange' },
      { label: 'Units Already Ordered', value: formatNumber(sum('unitsOnOrder')), icon: ShoppingCart, color: 'blue' },
      { label: 'Units to Order', value: formatNumber(sum('suggestedQuantity')), icon: Boxes, color: 'purple' },
      { label: 'Estimated Cost', value: formatMoney(sum('estimatedCost')), icon: Banknote, color: 'green' },
    ],
    analytics: () => [
      { label: 'Units Sold', value: formatNumber(data.unitsSold), icon: ShoppingCart, color: 'blue' },
      { label: 'Cost of Units Sold', value: formatMoney(data.costOfUnitsSold), icon: Banknote, color: 'purple' },
      { label: 'Out / Running Out', value: `${data.outOfStockProducts} / ${data.runningOutProducts}`, icon: AlertTriangle, color: 'orange' },
      { label: `Stock Not Selling (${data.notSellingProducts})`, value: formatMoney(data.notSellingValue), icon: PackageX, color: 'orange' },
    ],
    audit: () => [
      { label: 'Adjustments', value: formatNumber(data.adjustmentCount), icon: ClipboardList, color: 'purple' },
      { label: 'Units Added', value: formatNumber(data.unitsAdded), icon: Boxes, color: 'green' },
      { label: 'Units Removed', value: formatNumber(data.unitsRemoved), icon: PackageX, color: 'orange' },
      { label: 'Value Removed', value: formatMoney(data.valueRemoved), icon: Banknote, color: 'blue' },
    ],
  }[activeTab.value]()
})

const notice = computed(() => {
  const data = report.value
  if (!data) return ''

  if (activeTab.value === 'valuation' && data.productsWithoutCost > 0) {
    return `${data.productsWithoutCost} product(s) have no cost price, so they are not in the cost value or profit.`
  }
  if (activeTab.value === 'audit' && data.removalsWithoutCost > 0) {
    return `${data.removalsWithoutCost} removal(s) had no known cost, so they are not in the value removed.`
  }
  if (activeTab.value === 'reorder' && data.some((row) => row.lastUnitCost === null)) {
    return 'Some products have no known cost, so they are not in the estimated cost.'
  }
  return ''
})

const chartData = computed(() => ({
  labels: report.value.monthlyFlow.map(({ month }) => {
    const [year, monthNumber] = month.split('-').map(Number)
    return new Date(year, monthNumber - 1).toLocaleDateString('en-PK', {
      month: 'short',
      year: 'numeric',
    })
  }),
  datasets: [
    { label: 'Units in', data: report.value.monthlyFlow.map((item) => item.unitsIn), backgroundColor: '#4f46e5' },
    { label: 'Units out', data: report.value.monthlyFlow.map((item) => item.unitsOut), backgroundColor: '#ea580c' },
  ].map((dataset) => ({ ...dataset, borderRadius: 4, maxBarThickness: 24 })),
}))

const chartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  interaction: { mode: 'index', intersect: false },
  plugins: { legend: { position: 'bottom' } },
  scales: {
    x: { grid: { display: false } },
    y: { beginAtZero: true, ticks: { precision: 0 }, grid: { color: '#eef1f6' } },
  },
}

async function download(format) {
  downloading.value = true
  error.value = ''

  const isMovements = activeTab.value === 'movements'
  const name = isMovements ? 'movements' : 'valuation'

  try {
    const response = await inventoryService.exportReport(name, {
      format,
      ...(isMovements ? movementParams() : {}),
    })
    const url = URL.createObjectURL(response.data)
    const link = document.createElement('a')
    link.href = url
    link.download = `stock-${name}-${toDateInput(new Date())}.${format}`
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    error.value = 'Unable to download the report. Please try again.'
  } finally {
    downloading.value = false
  }
}

function openCostEditor(item) {
  editorError.value = ''
  editor.value = {
    kind: 'cost',
    productId: item.productId,
    name: item.name,
    unitCost: item.averageCost === null ? '' : Number(Number(item.averageCost).toFixed(2)),
    reason: '',
  }
}

function openReorderEditor(product) {
  editorError.value = ''
  editor.value = {
    kind: 'reorder',
    // Without a row, the person picks the product in the form
    choose: !product,
    productId: product?.productId ?? '',
    name: product?.name ?? '',
    lowStockThreshold: product?.lowStockThreshold ?? '',
    reorderQuantity: product?.reorderQuantity ?? '',
  }
}

function fillReorderEditor() {
  const product = products.value.find((item) => item.id === editor.value.productId)
  if (!product) return

  editor.value.lowStockThreshold = product.lowStockThreshold
  editor.value.reorderQuantity = product.reorderQuantity ?? ''
}

async function saveEditor() {
  const { kind, productId, unitCost, reason, lowStockThreshold, reorderQuantity } = editor.value

  if (kind === 'cost' && (!(Number(unitCost) > 0) || !reason.trim())) {
    editorError.value = 'Enter a cost greater than zero and a reason.'
    return
  }

  if (
    kind === 'reorder' &&
    (!productId ||
      lowStockThreshold === '' ||
      !Number.isInteger(Number(lowStockThreshold)) ||
      Number(lowStockThreshold) < 0 ||
      (reorderQuantity !== '' &&
        (!Number.isInteger(Number(reorderQuantity)) || Number(reorderQuantity) < 1)))
  ) {
    editorError.value = 'Choose a product and enter valid whole numbers.'
    return
  }

  saving.value = true
  editorError.value = ''

  try {
    if (kind === 'cost') {
      await inventoryService.updateCost(productId, {
        unitCost: Number(unitCost),
        reason: reason.trim(),
      })
      success.value = 'Cost price updated.'
    } else {
      await inventoryService.updateReorderSettings(productId, {
        lowStockThreshold: Number(lowStockThreshold),
        reorderQuantity: reorderQuantity === '' ? null : Number(reorderQuantity),
      })
      success.value = 'Reorder level updated.'
    }

    editor.value = null
    await Promise.all([loadReport(), loadProducts()])
  } catch (err) {
    const data = err.response?.data
    editorError.value =
      Object.values(data?.fieldErrors || {})[0] || data?.message || 'Unable to save. Please try again.'
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadReport()
  loadProducts()
})
</script>

<template>
  <div class="stock-reports-page">
    <div class="page-header">
      <div class="page-title">
        <div class="title-icon"><ClipboardList :size="23" /></div>
        <div>
          <h1>Stock Reports</h1>
          <p>See what your stock is worth, how it moves and what to order next.</p>
        </div>
      </div>
      <button class="btn-secondary" :disabled="loading" @click="loadReport">
        <RefreshCw :size="16" :class="{ spin: loading }" /> Refresh
      </button>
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

    <div v-if="activeTab === 'movements' || activeTab === 'audit'" class="filters">
      <label>From <input v-model="filters.from" type="date" @change="loadReport" /></label>
      <label>To <input v-model="filters.to" type="date" @change="loadReport" /></label>
      <template v-if="activeTab === 'movements'">
        <label>
          Type
          <select v-model="filters.type" @change="loadReport">
            <option value="">All types</option>
            <option v-for="(label, value) in MOVEMENT_TYPES" :key="value" :value="value">
              {{ label }}
            </option>
          </select>
        </label>
        <label>
          Product
          <select v-model="filters.productId" @change="loadReport">
            <option value="">All products</option>
            <option v-for="product in products" :key="product.id" :value="product.id">
              {{ product.name }} ({{ product.sku }})
            </option>
          </select>
        </label>
      </template>
    </div>

    <div v-if="activeTab === 'analytics'" class="filters">
      <label>
        Period
        <select v-model.number="analyticsDays" @change="loadReport">
          <option :value="30">Last 30 days</option>
          <option :value="90">Last 90 days</option>
          <option :value="180">Last 180 days</option>
          <option :value="365">Last 365 days</option>
        </select>
      </label>
    </div>

    <div v-if="loading && !report" class="content-card empty-state">
      <RefreshCw class="spin" :size="22" /> Loading report...
    </div>

    <template v-else-if="report">
      <div class="stats-grid">
        <div v-for="card in cards" :key="card.label" class="stat-card">
          <div class="stat-icon" :class="card.color"><component :is="card.icon" :size="21" /></div>
          <div>
            <p>{{ card.label }}</p>
            <h2>{{ card.value }}</h2>
          </div>
        </div>
      </div>

      <div v-if="notice" class="message warning"><AlertTriangle :size="17" /> {{ notice }}</div>

      <section v-if="activeTab === 'analytics'" class="content-card chart-card">
        <h2>Units In and Out</h2>
        <p>Last 6 months, all products.</p>
        <div class="chart-box"><Bar :data="chartData" :options="chartOptions" /></div>
      </section>

      <section
        v-if="activeTab === 'valuation' && report.categories.length > 0"
        class="content-card"
      >
        <h2>Value by Category</h2>
        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Category</th>
                <th class="number">Units</th>
                <th class="number">Value (Cost)</th>
                <th class="number">Value (Selling)</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="category in report.categories" :key="category.category">
                <td><strong>{{ category.category }}</strong></td>
                <td class="number">{{ formatNumber(category.units) }}</td>
                <td class="number">{{ formatMoney(category.costValue) }}</td>
                <td class="number">{{ formatMoney(category.retailValue) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section
        v-if="(activeTab === 'movements' && report.types.length > 0) || (activeTab === 'audit' && report.categories.length > 0)"
        class="content-card"
      >
        <h2>{{ activeTab === 'audit' ? 'By Category' : 'By Type' }}</h2>
        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>{{ activeTab === 'audit' ? 'Category' : 'Type' }}</th>
                <th class="number">Count</th>
                <th class="number">Units In</th>
                <th class="number">Units Out</th>
                <th v-if="activeTab === 'audit'" class="number">Value Removed</th>
              </tr>
            </thead>
            <tbody v-if="activeTab === 'movements'">
              <tr v-for="item in report.types" :key="item.type">
                <td><strong>{{ MOVEMENT_TYPES[item.type] || item.type }}</strong></td>
                <td class="number">{{ item.movementCount }}</td>
                <td class="number">{{ formatNumber(item.unitsIn) }}</td>
                <td class="number">{{ formatNumber(item.unitsOut) }}</td>
              </tr>
            </tbody>
            <tbody v-else>
              <tr v-for="item in report.categories" :key="item.category">
                <td><strong>{{ ADJUSTMENT_CATEGORIES[item.category] || item.category }}</strong></td>
                <td class="number">{{ item.adjustmentCount }}</td>
                <td class="number">{{ formatNumber(item.unitsAdded) }}</td>
                <td class="number">{{ formatNumber(item.unitsRemoved) }}</td>
                <td class="number">{{ formatMoney(item.valueRemoved) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="content-card details-card">
        <div class="table-header">
          <h2>
            {{
              {
                valuation: 'Value by Product',
                movements: 'All Movements',
                reorder: 'Products to Reorder',
                analytics: 'Product Performance',
                audit: 'Who Changed Stock and Why',
              }[activeTab]
            }}
          </h2>
          <div class="table-tools">
            <div class="search-box">
              <Search :size="17" />
              <input v-model="search" aria-label="Search" placeholder="Search..." />
            </div>
            <template v-if="activeTab === 'valuation' || activeTab === 'movements'">
              <button class="btn-secondary" :disabled="downloading" @click="download('csv')">
                <Download :size="15" /> CSV
              </button>
              <button class="btn-secondary" :disabled="downloading" @click="download('pdf')">
                <Download :size="15" /> PDF
              </button>
            </template>
            <button v-if="activeTab === 'reorder'" class="btn-secondary" @click="openReorderEditor()">
              <Pencil :size="15" /> Set Reorder Level
            </button>
          </div>
        </div>

        <div v-if="rows.length === 0" class="empty-state">
          <Boxes :size="30" />
          <strong>{{ search ? 'Nothing matches your search' : 'Nothing to show' }}</strong>
          <span v-if="!search && activeTab === 'reorder'">All products are above their reorder level.</span>
        </div>

        <div v-else class="table-wrapper">
          <table v-if="activeTab === 'valuation'">
            <thead>
              <tr>
                <th>Product</th>
                <th>Category</th>
                <th class="number">Stock</th>
                <th class="number">Average Cost</th>
                <th class="number">Selling Price</th>
                <th class="number">Value (Cost)</th>
                <th class="number">Possible Profit</th>
                <th v-if="isAdmin"></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.productId">
                <td>
                  <strong>{{ row.name }}</strong>
                  <small>{{ row.sku }}{{ row.active ? '' : ' · Inactive' }}</small>
                </td>
                <td>{{ row.category }}</td>
                <td class="number">{{ formatNumber(row.stockQuantity) }}</td>
                <td class="number">
                  <span v-if="row.averageCost === null" class="badge orange">Not set</span>
                  <template v-else>{{ formatMoney(row.averageCost) }}</template>
                </td>
                <td class="number">{{ formatMoney(row.price) }}</td>
                <td class="number"><strong>{{ formatMoney(row.costValue) }}</strong></td>
                <td class="number" :class="{ loss: row.potentialProfit < 0 }">
                  {{ formatMoney(row.potentialProfit) }}
                </td>
                <td v-if="isAdmin" class="number">
                  <button class="icon-btn" title="Edit cost price" @click="openCostEditor(row)">
                    <Pencil :size="15" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>

          <table v-else-if="activeTab === 'movements' || activeTab === 'audit'">
            <thead>
              <tr>
                <th>Date</th>
                <th>Product</th>
                <th>{{ activeTab === 'audit' ? 'Category' : 'Type' }}</th>
                <th class="number">Before</th>
                <th class="number">Change</th>
                <th class="number">After</th>
                <th class="number">Value</th>
                <th>Reason</th>
                <th v-if="activeTab === 'audit'">Changed By</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.id">
                <td>{{ formatDateTime(row.createdAt) }}</td>
                <td><strong>{{ row.productName }}</strong><small>{{ row.sku }}</small></td>
                <td>
                  {{ activeTab === 'audit' ? ADJUSTMENT_CATEGORIES[row.category] : MOVEMENT_TYPES[row.type] }}
                </td>
                <td class="number">{{ formatNumber(row.previousQuantity) }}</td>
                <td class="number">
                  <span class="badge" :class="row.quantityChange > 0 ? 'green' : 'red'">
                    {{ row.quantityChange > 0 ? '+' : '' }}{{ formatNumber(row.quantityChange) }}
                  </span>
                </td>
                <td class="number"><strong>{{ formatNumber(row.newQuantity) }}</strong></td>
                <td class="number">{{ formatMoney(row.totalValue) }}</td>
                <td class="reason" :title="row.reason">{{ row.reason }}</td>
                <td v-if="activeTab === 'audit'">{{ row.performedBy || 'Not recorded' }}</td>
              </tr>
            </tbody>
          </table>

          <table v-else-if="activeTab === 'reorder'">
            <thead>
              <tr>
                <th>Product</th>
                <th class="number">Stock</th>
                <th class="number">Reorder Level</th>
                <th class="number">On Order</th>
                <th class="number">Suggested Order</th>
                <th>Last Supplier</th>
                <th class="number">Last Cost</th>
                <th class="number">Estimated Cost</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.productId">
                <td><strong>{{ row.name }}</strong><small>{{ row.sku }}</small></td>
                <td class="number">
                  <span class="badge" :class="row.stockQuantity === 0 ? 'red' : 'orange'">
                    {{ formatNumber(row.stockQuantity) }}
                  </span>
                </td>
                <td class="number">{{ formatNumber(row.lowStockThreshold) }}</td>
                <td class="number">{{ formatNumber(row.unitsOnOrder) }}</td>
                <td class="number">
                  <span v-if="row.suggestedQuantity === 0" class="badge green">Enough ordered</span>
                  <strong v-else>{{ formatNumber(row.suggestedQuantity) }}</strong>
                </td>
                <td>{{ row.supplierName || '—' }}</td>
                <td class="number">{{ formatMoney(row.lastUnitCost) }}</td>
                <td class="number">{{ formatMoney(row.estimatedCost) }}</td>
                <td class="number">
                  <button class="icon-btn" title="Edit reorder level" @click="openReorderEditor(row)">
                    <Pencil :size="15" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>

          <table v-else>
            <thead>
              <tr>
                <th>Product</th>
                <th>Status</th>
                <th class="number">Units Sold</th>
                <th class="number">Sold per Day</th>
                <th class="number">Stock</th>
                <th class="number">Days of Stock Left</th>
                <th class="number">Stock Value</th>
                <th>Last Sold</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.productId">
                <td><strong>{{ row.name }}</strong><small>{{ row.sku }}</small></td>
                <td>
                  <span class="badge" :class="`status-${row.status.toLowerCase()}`">
                    {{ STATUS_LABELS[row.status] }}
                  </span>
                </td>
                <td class="number">{{ formatNumber(row.unitsSold) }}</td>
                <td class="number">{{ row.averageDailySales }}</td>
                <td class="number">{{ formatNumber(row.stockQuantity) }}</td>
                <td class="number">
                  {{ row.daysOfStockLeft === null ? '—' : formatNumber(row.daysOfStockLeft) }}
                </td>
                <td class="number">{{ formatMoney(row.stockValue) }}</td>
                <td>{{ formatDate(row.lastSoldAt) }}</td>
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
            <h2>{{ editor.kind === 'cost' ? 'Edit Cost Price' : 'Set Reorder Level' }}</h2>
            <p v-if="editor.name">{{ editor.name }}</p>
          </div>
          <button type="button" class="icon-btn" aria-label="Close" @click="editor = null">
            <X :size="18" />
          </button>
        </div>

        <div v-if="editorError" class="message error">{{ editorError }}</div>

        <template v-if="editor.kind === 'cost'">
          <div class="form-group">
            <label for="cost-price">Cost Price per Unit (PKR) *</label>
            <input id="cost-price" v-model="editor.unitCost" type="number" min="0.01" step="0.01" />
          </div>
          <div class="form-group">
            <label for="cost-reason">Reason *</label>
            <input
              id="cost-reason"
              v-model="editor.reason"
              maxlength="300"
              placeholder="e.g. Corrected from supplier bill"
            />
          </div>
          <p class="hint">
            Stock quantity stays the same. New purchases will keep updating this average.
          </p>
        </template>

        <template v-else>
          <div v-if="editor.choose" class="form-group">
            <label for="reorder-product">Product *</label>
            <select id="reorder-product" v-model="editor.productId" @change="fillReorderEditor">
              <option value="" disabled>Select a product</option>
              <option v-for="product in products" :key="product.id" :value="product.id">
                {{ product.name }} ({{ product.sku }})
              </option>
            </select>
          </div>
          <div class="form-group">
            <label for="reorder-level">Reorder Level *</label>
            <input id="reorder-level" v-model="editor.lowStockThreshold" type="number" min="0" step="1" />
          </div>
          <div class="form-group">
            <label for="reorder-quantity">Reorder Quantity</label>
            <input
              id="reorder-quantity"
              v-model="editor.reorderQuantity"
              type="number"
              min="1"
              step="1"
              placeholder="Leave empty for an automatic suggestion"
            />
          </div>
          <p class="hint">You get a low stock alert when stock falls to the reorder level.</p>
        </template>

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
.stock-reports-page { padding: 4px 0 24px; color: var(--text-primary, #172033); }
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
.chart-box { height: 260px; margin-top: 14px; }
.table-header { display: flex; align-items: center; justify-content: space-between; gap: 15px; margin-bottom: 16px; }
.table-tools { display: flex; flex-wrap: wrap; gap: 10px; }
.search-box { display: flex; align-items: center; gap: 9px; width: 220px; padding: 9px 12px; border: 1px solid var(--border, #e5e7eb); border-radius: 9px; color: #98a2b3; }
.search-box input { width: 100%; border: 0; outline: 0; background: transparent; color: var(--text-primary, #172033); font-size: 13px; }
.table-wrapper { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; white-space: nowrap; }
th { padding: 13px 14px; background: var(--surface-muted, #f8fafc); color: var(--text-secondary, #8490a4); font-size: 11px; text-align: left; text-transform: uppercase; }
td { padding: 13px 14px; border-top: 1px solid var(--border, #edf0f5); font-size: 12px; }
td small { display: block; margin-top: 4px; color: var(--text-secondary, #8490a4); font-size: 11px; }
.number { text-align: right; font-variant-numeric: tabular-nums; }
.loss { color: #dc2626; }
.reason { max-width: 240px; overflow: hidden; text-overflow: ellipsis; }
.badge { display: inline-block; padding: 5px 9px; border-radius: 20px; background: #f1f5f9; color: #475569; font-weight: 700; }
.badge.green, .badge.status-healthy { background: #e9f9f0; color: #15803d; }
.badge.red, .badge.status-out_of_stock { background: #feecec; color: #dc2626; }
.badge.orange, .badge.status-running_out, .badge.status-not_selling { background: #fff4e5; color: #c2410c; }
.badge.status-overstocked, .badge.status-new { background: #eaf4ff; color: #2563eb; }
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
  .search-box { width: 100%; box-sizing: border-box; }
}
</style>
