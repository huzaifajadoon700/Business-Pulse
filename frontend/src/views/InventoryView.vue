
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  Boxes, Package, RefreshCw, Plus, Minus,
  History, AlertTriangle, Search,
} from 'lucide-vue-next'

import productService from '../services/productService'
import inventoryService from '../services/inventoryService'
import { ADJUSTMENT_CATEGORIES, MOVEMENT_TYPES } from '../utils/inventoryLabels'

const products = ref([])
const history = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const success = ref('')
const search = ref('')

const form = ref({
  productId: '',
  movementType: 'IN',
  quantity: 1,
  category: 'OTHER',
  unitCost: '',
  reason: '',
})

const selectedProduct = computed(() =>
  products.value.find(p => p.id === Number(form.value.productId))
)

const lowStockProducts = computed(() =>
  products.value.filter(p =>
    Number(p.stockQuantity) <= Number(p.lowStockThreshold)
  )
)

const totalUnits = computed(() =>
  products.value.reduce((sum, p) => sum + Number(p.stockQuantity || 0), 0)
)

const filteredHistory = computed(() => {
  const query = search.value.trim().toLowerCase()

  if (!query) return history.value

  return history.value.filter(item =>
    item.product?.name?.toLowerCase().includes(query) ||
    item.product?.sku?.toLowerCase().includes(query) ||
    item.reason?.toLowerCase().includes(query)
  )
})

async function fetchData() {
  loading.value = true
  error.value = ''

  try {
    const [productResponse, historyResponse] = await Promise.all([
      productService.getAll(),
      inventoryService.getAllHistory(),
    ])

    products.value = productResponse.data
    history.value = historyResponse.data
  } catch (err) {
    error.value =
      err.response?.data?.message || 'Unable to load inventory data.'
  } finally {
    loading.value = false
  }
}

async function adjustStock() {
  error.value = ''
  success.value = ''

  if (!form.value.productId) {
    error.value = 'Please select a product.'
    return
  }

  if (!Number.isInteger(Number(form.value.quantity)) || Number(form.value.quantity) <= 0) {
    error.value = 'Quantity must be a positive whole number.'
    return
  }

  if (!form.value.reason.trim()) {
    error.value = 'Please enter a reason for this adjustment.'
    return
  }

  const isStockIn = form.value.movementType === 'IN'
  const unitCost =
    isStockIn && form.value.unitCost !== '' ? Number(form.value.unitCost) : null

  if (unitCost !== null && unitCost < 0) {
    error.value = 'Unit cost cannot be negative.'
    return
  }

  const quantityChange = isStockIn
    ? Number(form.value.quantity)
    : -Number(form.value.quantity)

  saving.value = true

  try {
    await inventoryService.adjustStock({
      productId: Number(form.value.productId),
      quantityChange,
      reason: form.value.reason.trim(),
      category: form.value.category,
      unitCost,
    })

    success.value = 'Stock adjusted successfully.'

    form.value.quantity = 1
    form.value.unitCost = ''
    form.value.category = 'OTHER'
    form.value.reason = ''

    await fetchData()
  } catch (err) {
    error.value =
      err.response?.data?.message || 'Unable to adjust stock.'
  } finally {
    saving.value = false
  }
}

function formatDate(value) {
  if (!value) return '—'
  return new Date(value).toLocaleString()
}

onMounted(fetchData)

const paging = useTable(filteredHistory, {
  date: 'createdAt',
  product: 'product.name',
  sku: 'product.sku',
  type: 'movementType',
  previous: 'previousQuantity',
  change: 'quantityChange',
  new: 'newQuantity',
  reason: 'reason',
})
</script>

<template>
  <div class="inventory-page">
    <div class="page-header">
      <div class="page-title">
        <div class="title-icon"><Boxes :size="23" /></div>
        <div>
          <h1>Inventory Management</h1>
          <p>Adjust stock levels and track inventory movements.</p>
        </div>
      </div>

      <button class="btn-secondary" @click="fetchData">
        <RefreshCw :size="16" /> Refresh
      </button>
    </div>

    <div v-if="error" class="message error">
      <AlertTriangle :size="17" /> {{ error }}
    </div>
    <div v-if="success" class="message success">
      {{ success }}
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon purple"><Package :size="21" /></div>
        <div><p>Total Products</p><h2>{{ products.length }}</h2></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon blue"><Boxes :size="21" /></div>
        <div><p>Total Stock Units</p><h2>{{ totalUnits.toLocaleString() }}</h2></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><AlertTriangle :size="21" /></div>
        <div><p>Low Stock Products</p><h2>{{ lowStockProducts.length }}</h2></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><History :size="21" /></div>
        <div><p>Stock Movements</p><h2>{{ history.length }}</h2></div>
      </div>
    </div>

    <div class="main-grid">
      <section class="content-card adjustment-card">
        <div class="section-heading">
          <div>
            <h2>Adjust Stock</h2>
            <p>Record incoming or outgoing inventory.</p>
          </div>
          <Boxes :size="21" />
        </div>

        <form @submit.prevent="adjustStock">
          <div class="form-group">
            <label>Select Product *</label>
            <select v-model="form.productId" required>
              <option value="" disabled>Select a product</option>
              <option v-for="product in products" :key="product.id" :value="product.id">
                {{ product.name }} ({{ product.sku }})
              </option>
            </select>
          </div>

          <div v-if="selectedProduct" class="stock-info">
            <span>Current stock</span>
            <strong>{{ selectedProduct.stockQuantity }} units</strong>
          </div>

          <div class="form-group">
            <label>Movement Type *</label>
            <div class="type-options">
              <button
                type="button"
                :class="{ selected: form.movementType === 'IN' }"
                @click="form.movementType = 'IN'"
              >
                <Plus :size="17" /> Stock In
              </button>
              <button
                type="button"
                :class="{ selected: form.movementType === 'OUT' }"
                @click="form.movementType = 'OUT'"
              >
                <Minus :size="17" /> Stock Out
              </button>
            </div>
          </div>

          <div class="form-group">
            <label>Quantity *</label>
            <input v-model.number="form.quantity" type="number" min="1" step="1" required />
          </div>

          <div v-if="form.movementType === 'IN'" class="form-group">
            <label for="unit-cost">Unit Cost (PKR)</label>
            <input
              id="unit-cost"
              v-model="form.unitCost"
              type="number"
              min="0"
              step="0.01"
              placeholder="Leave empty to use the current average cost"
            />
          </div>

          <div class="form-group">
            <label for="adjustment-category">Category *</label>
            <select id="adjustment-category" v-model="form.category">
              <option v-for="(label, value) in ADJUSTMENT_CATEGORIES" :key="value" :value="value">
                {{ label }}
              </option>
            </select>
          </div>

          <div class="form-group">
            <label>Reason *</label>
            <textarea
              v-model="form.reason"
              rows="3"
              maxlength="500"
              required
              placeholder="e.g. New stock received, damaged items..."
            />
          </div>

          <button class="btn-primary submit-btn" type="submit" :disabled="saving || loading">
            {{ saving ? 'Saving...' : 'Save Stock Adjustment' }}
          </button>
        </form>
      </section>

      <section class="content-card low-stock-card">
        <div class="section-heading">
          <div>
            <h2>Low Stock Alerts</h2>
            <p>Products at or below their stock threshold.</p>
          </div>
          <AlertTriangle :size="21" />
        </div>

        <div v-if="loading" class="empty-state">Loading...</div>
        <div v-else-if="lowStockProducts.length === 0" class="empty-state">
          <Boxes :size="30" />
          <strong>All stock levels look good</strong>
          <span>No low-stock products right now.</span>
        </div>

        <div v-else class="low-stock-list">
          <div v-for="product in lowStockProducts" :key="product.id" class="low-stock-item">
            <div>
              <strong>{{ product.name }}</strong>
              <small>{{ product.sku }} · Threshold: {{ product.lowStockThreshold }}</small>
            </div>
            <span :class="Number(product.stockQuantity) === 0 ? 'out' : 'low'">
              {{ product.stockQuantity }} left
            </span>
          </div>
        </div>
      </section>
    </div>

    <section class="content-card history-card">
      <div class="table-header">
        <div>
          <h2>Inventory History</h2>
          <p>Recent stock adjustments across all products.</p>
        </div>
        <div class="search-box">
          <Search :size="17" />
          <input v-model="search" placeholder="Search product or reason..." />
        </div>
      </div>

      <div v-if="loading" class="empty-state">
        <RefreshCw class="spin" :size="22" /> Loading inventory history...
      </div>

      <div v-else-if="filteredHistory.length === 0" class="empty-state">
        <History :size="32" />
        <strong>No inventory movements yet</strong>
        <span>Stock adjustments will appear here.</span>
      </div>

      <div v-else class="table-wrapper">
        <table>
          <thead>
            <tr>
              <SortHeader :table="paging" column="date">Date</SortHeader>
              <SortHeader :table="paging" column="product">Product</SortHeader>
              <SortHeader :table="paging" column="sku">SKU</SortHeader>
              <SortHeader :table="paging" column="type">Type</SortHeader>
              <SortHeader :table="paging" column="previous">Previous Stock</SortHeader>
              <SortHeader :table="paging" column="change">Change</SortHeader>
              <SortHeader :table="paging" column="new">New Stock</SortHeader>
              <SortHeader :table="paging" column="reason">Reason</SortHeader>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in paging.rows" :key="item.id">
              <td>{{ formatDate(item.createdAt) }}</td>
              <td><strong>{{ item.product?.name || '—' }}</strong></td>
              <td>{{ item.product?.sku || '—' }}</td>
              <td>{{ MOVEMENT_TYPES[item.movementType] || '—' }}</td>
              <td>{{ item.previousQuantity }}</td>
              <td>
                <span class="change" :class="item.quantityChange > 0 ? 'increase' : 'decrease'">
                  {{ item.quantityChange > 0 ? '+' : '' }}{{ item.quantityChange }}
                </span>
              </td>
              <td><strong>{{ item.newQuantity }}</strong></td>
              <td class="reason">{{ item.reason }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <TablePager :table="paging" />
    </section>
  </div>
</template>

<style scoped>
.inventory-page { padding: 4px 0 24px; color: var(--text-primary, #172033); }
.page-header, .page-title { display: flex; align-items: center; gap: 14px; }
.page-header { justify-content: space-between; margin-bottom: 25px; }
.title-icon, .stat-icon { display: grid; place-items: center; border-radius: 11px; }
.title-icon { width: 48px; height: 48px; background: #eef2ff; color: #4f46e5; }
.page-header h1 { margin: 0 0 5px; font-size: 25px; }
.page-header p, .section-heading p, .table-header p { margin: 0; color: var(--text-secondary, #8490a4); font-size: 13px; }
.btn-primary, .btn-secondary { display: inline-flex; align-items: center; justify-content: center; gap: 8px; padding: 10px 15px; border-radius: 9px; font-size: 13px; font-weight: 600; cursor: pointer; border: 1px solid transparent; }
.btn-primary { color: white; background: #4f46e5; }
.btn-primary:disabled { opacity: .6; cursor: not-allowed; }
.btn-secondary { color: var(--text-primary, #344054); background: var(--surface, white); border-color: var(--border, #e5e7eb); }
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; margin-bottom: 22px; }
.stat-card { display: flex; align-items: center; gap: 14px; padding: 20px; background: var(--surface, white); border: 1px solid var(--border, #edf0f5); border-radius: 13px; }
.stat-icon { width: 43px; height: 43px; }
.stat-icon.purple { background: #eef2ff; color: #4f46e5; }
.stat-icon.blue { background: #eaf4ff; color: #2563eb; }
.stat-icon.orange { background: #fff4e5; color: #ea580c; }
.stat-icon.green { background: #e9f9f0; color: #16a34a; }
.stat-card p { margin: 0 0 6px; color: var(--text-secondary, #8490a4); font-size: 12px; }
.stat-card h2 { margin: 0; font-size: 23px; }
.main-grid { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 18px; margin-bottom: 22px; }
.content-card { overflow: hidden; padding: 21px; background: var(--surface, white); border: 1px solid var(--border, #edf0f5); border-radius: 13px; }
.section-heading { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 22px; color: #4f46e5; }
.section-heading h2, .table-header h2 { margin: 0 0 6px; color: var(--text-primary, #172033); font-size: 16px; }
.form-group { display: flex; flex-direction: column; gap: 7px; margin-bottom: 16px; }
.form-group label { font-size: 12px; font-weight: 600; color: var(--text-primary, #344054); }
.form-group input, .form-group select, .form-group textarea { box-sizing: border-box; width: 100%; padding: 10px 11px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; background: var(--surface, white); color: var(--text-primary, #172033); font-size: 13px; }
.form-group textarea { resize: vertical; }
.stock-info { display: flex; justify-content: space-between; padding: 12px; margin: -3px 0 17px; border-radius: 8px; background: var(--surface-muted, #f8fafc); font-size: 12px; }
.type-options { display: grid; grid-template-columns: 1fr 1fr; gap: 9px; }
.type-options button { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 11px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; background: var(--surface, white); color: var(--text-secondary, #64748b); cursor: pointer; }
.type-options button.selected:first-child { border-color: #16a34a; background: #e9f9f0; color: #15803d; }
.type-options button.selected:last-child { border-color: #dc2626; background: #feecec; color: #dc2626; }
.submit-btn { width: 100%; }
.low-stock-list { display: flex; flex-direction: column; gap: 0; max-height: 380px; overflow-y: auto; }
.low-stock-item { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 14px 0; border-bottom: 1px solid var(--border, #edf0f5); }
.low-stock-item:last-child { border-bottom: 0; }
.low-stock-item strong, .low-stock-item small { display: block; }
.low-stock-item strong { font-size: 13px; }
.low-stock-item small { margin-top: 4px; color: var(--text-secondary, #8490a4); font-size: 11px; }
.low-stock-item span { white-space: nowrap; font-size: 11px; font-weight: 700; }
.low-stock-item .low { color: #c2410c; }
.low-stock-item .out { color: #dc2626; }
.table-header { display: flex; justify-content: space-between; align-items: center; gap: 15px; margin-bottom: 18px; }
.search-box { display: flex; align-items: center; gap: 9px; width: 260px; padding: 9px 12px; border: 1px solid var(--border, #e5e7eb); border-radius: 9px; color: #98a2b3; }
.search-box input { width: 100%; border: 0; outline: 0; background: transparent; color: var(--text-primary, #172033); font-size: 13px; }
.table-wrapper { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; white-space: nowrap; }
th { padding: 13px 14px; text-align: left; background: var(--surface-muted, #f8fafc); color: var(--text-secondary, #8490a4); font-size: 11px; text-transform: uppercase; }
td { padding: 14px; border-top: 1px solid var(--border, #edf0f5); font-size: 12px; }
.change { display: inline-block; padding: 5px 8px; border-radius: 20px; font-weight: 700; }
.change.increase { background: #e9f9f0; color: #15803d; }
.change.decrease { background: #feecec; color: #dc2626; }
.reason { max-width: 250px; overflow: hidden; text-overflow: ellipsis; }
.empty-state { min-height: 190px; display: flex; flex-direction: column; justify-content: center; align-items: center; gap: 10px; color: var(--text-secondary, #8490a4); text-align: center; font-size: 13px; }
.empty-state strong { color: var(--text-primary, #172033); }
.message { display: flex; gap: 9px; padding: 12px 15px; margin-bottom: 16px; border-radius: 9px; font-size: 13px; }
.message.error { background: #fff1f0; color: #c62828; }
.message.success { background: #e9f9f0; color: #15803d; }
.spin { animation: spin 1s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
@media (max-width: 1000px) { .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 700px) { .main-grid { grid-template-columns: 1fr; } .page-header, .table-header { align-items: stretch; flex-direction: column; } .search-box { width: auto; } .stats-grid { grid-template-columns: 1fr; } }
</style>
