
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  Plus, Search, RefreshCw, Eye, PackageCheck, XCircle,
  ShoppingCart, Truck, Clock, CheckCircle, AlertCircle,
  Trash2, X, CalendarDays, Boxes
} from 'lucide-vue-next'

import api from '../services/api'
import purchaseService from '../services/purchaseService'

const purchases = ref([])
const suppliers = ref([])
const products = ref([])

const loading = ref(false)
const saving = ref(false)
const error = ref('')
const success = ref('')

const search = ref('')
const statusFilter = ref('ALL')

const showCreateModal = ref(false)
const showDetailsModal = ref(false)
const showReceiveModal = ref(false)

const selectedPurchase = ref(null)

const form = ref({
  supplierId: '',
  notes: '',
  items: [{ productId: '', quantity: 1, unitCost: '' }]
})

const receiveItems = ref([])

const formatCurrency = (value) =>
  new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 2
  }).format(Number(value || 0))

const formatDate = (value) => {
  if (!value) return '—'
  return new Date(value).toLocaleDateString('en-PK', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  })
}

const statusClass = (status) => {
  const classes = {
    ORDERED: 'status-ordered',
    PARTIALLY_RECEIVED: 'status-partial',
    RECEIVED: 'status-received',
    CANCELLED: 'status-cancelled'
  }
  return classes[status] || ''
}

const statusLabel = (status) => ({
  ORDERED: 'Ordered',
  PARTIALLY_RECEIVED: 'Partially Received',
  RECEIVED: 'Received',
  CANCELLED: 'Cancelled'
}[status] || status)

const totalPurchases = computed(() => purchases.value.length)

const orderedCount = computed(() =>
  purchases.value.filter(p => p.status === 'ORDERED').length
)

const partialCount = computed(() =>
  purchases.value.filter(p => p.status === 'PARTIALLY_RECEIVED').length
)

const receivedCount = computed(() =>
  purchases.value.filter(p => p.status === 'RECEIVED').length
)

const filteredPurchases = computed(() => {
  const term = search.value.toLowerCase().trim()

  return purchases.value.filter(purchase => {
    const supplierName = purchase.supplier?.name || ''
    const matchesSearch =
      String(purchase.id).includes(term) ||
      supplierName.toLowerCase().includes(term)

    const matchesStatus =
      statusFilter.value === 'ALL' ||
      purchase.status === statusFilter.value

    return matchesSearch && matchesStatus
  })
})

const createTotal = computed(() =>
  form.value.items.reduce((total, item) => {
    return total + Number(item.quantity || 0) * Number(item.unitCost || 0)
  }, 0)
)

const loadData = async () => {
  loading.value = true
  error.value = ''

  try {
    const [purchaseRes, supplierRes, productRes] = await Promise.all([
      purchaseService.getAll(),
      api.get('/suppliers/active'),
      api.get('/products')
    ])

    purchases.value = Array.isArray(purchaseRes.data)
      ? purchaseRes.data
      : []

    suppliers.value = Array.isArray(supplierRes.data)
      ? supplierRes.data
      : []

    products.value = Array.isArray(productRes.data)
      ? productRes.data.filter(product => product.active !== false)
      : []
  } catch (err) {
    error.value = err.response?.data?.message ||
      'Unable to load purchase management data.'
  } finally {
    loading.value = false
  }
}

const addItem = () => {
  form.value.items.push({
    productId: '',
    quantity: 1,
    unitCost: ''
  })
}

const removeItem = (index) => {
  if (form.value.items.length > 1) {
    form.value.items.splice(index, 1)
  }
}

const onProductChange = (item) => {
  const product = products.value.find(
    p => String(p.id) === String(item.productId)
  )

  if (product) {
    // Suggest what we usually pay. The selling price is not a cost.
    item.unitCost = product.averageCost == null
      ? ''
      : Number(Number(product.averageCost).toFixed(2))
  }
}

const resetForm = () => {
  form.value = {
    supplierId: '',
    notes: '',
    items: [{ productId: '', quantity: 1, unitCost: '' }]
  }
}

const createPurchase = async () => {
  error.value = ''
  success.value = ''

  if (!form.value.supplierId) {
    error.value = 'Please select a supplier.'
    return
  }

  if (!form.value.items.length ||
      form.value.items.some(item =>
        !item.productId ||
        Number(item.quantity) <= 0 ||
        item.unitCost === '' ||
        Number(item.unitCost) < 0
      )) {
    error.value = 'Please enter valid product, quantity and unit cost.'
    return
  }

  const duplicateProducts = form.value.items
    .map(item => item.productId)
    .filter((id, index, array) => array.indexOf(id) !== index)

  if (duplicateProducts.length) {
    error.value = 'A product can only be added once. Update its quantity instead.'
    return
  }

  saving.value = true

  try {
    const payload = {
      supplierId: Number(form.value.supplierId),
      notes: form.value.notes,
      items: form.value.items.map(item => ({
        productId: Number(item.productId),
        quantity: Number(item.quantity),
        unitCost: Number(item.unitCost)
      }))
    }

    await purchaseService.create(payload)

    showCreateModal.value = false
    resetForm()
    success.value = 'Purchase order created successfully.'
    await loadData()
  } catch (err) {
    error.value = err.response?.data?.message ||
      'Failed to create purchase order.'
  } finally {
    saving.value = false
  }
}

const openDetails = async (purchase) => {
  error.value = ''

  try {
    const response = await purchaseService.getById(purchase.id)
    selectedPurchase.value = response.data
    showDetailsModal.value = true
  } catch (err) {
    error.value = err.response?.data?.message ||
      'Unable to load purchase details.'
  }
}

const openReceiveModal = (purchase) => {
  selectedPurchase.value = purchase

  receiveItems.value = (purchase.items || [])
    .filter(item => Number(item.quantityOrdered) > Number(item.quantityReceived))
    .map(item => ({
      itemId: item.id,
      productName: item.product?.name || 'Product',
      quantityOrdered: Number(item.quantityOrdered),
      quantityReceived: Number(item.quantityReceived || 0),
      quantity: 0
    }))

  showReceiveModal.value = true
}

const receivePurchase = async () => {
  error.value = ''
  success.value = ''

  const items = receiveItems.value
    .filter(item => Number(item.quantity) > 0)
    .map(item => ({
      itemId: Number(item.itemId),
      quantity: Number(item.quantity)
    }))

  if (!items.length) {
    error.value = 'Enter at least one receiving quantity.'
    return
  }

  const invalid = receiveItems.value.some(item =>
    Number(item.quantity) < 0 ||
    Number(item.quantity) >
      (item.quantityOrdered - item.quantityReceived)
  )

  if (invalid) {
    error.value = 'Receiving quantity cannot exceed the remaining quantity.'
    return
  }

  saving.value = true

  try {
    await purchaseService.receive(selectedPurchase.value.id, { items })

    showReceiveModal.value = false
    success.value = 'Stock received successfully.'
    await loadData()
  } catch (err) {
    error.value = err.response?.data?.message ||
      'Failed to receive stock.'
  } finally {
    saving.value = false
  }
}

const cancelPurchase = async (purchase) => {
  if (!confirm(`Cancel purchase order #${purchase.id}?`)) return

  error.value = ''
  success.value = ''

  try {
    await purchaseService.cancel(purchase.id)
    success.value = `Purchase order #${purchase.id} cancelled.`
    showDetailsModal.value = false
    await loadData()
  } catch (err) {
    error.value = err.response?.data?.message ||
      'Unable to cancel this purchase.'
  }
}

onMounted(loadData)

const paging = useTable(filteredPurchases, {
  id: 'id',
  supplier: 'supplier.name',
  items: (row) => row.items?.length || 0,
  total: (row) => Number(row.totalAmount),
  date: 'createdAt',
  status: 'status',
})
</script>

<template>
  <div class="purchases-page">
    <div class="page-header">
      <div>
        <h1>Purchase Management</h1>
        <p>Manage suppliers, purchase orders and incoming stock.</p>
      </div>

      <button class="primary-btn" @click="showCreateModal = true">
        <Plus :size="18" />
        New Purchase
      </button>
    </div>

    <div v-if="error" class="alert alert-error">
      <AlertCircle :size="18" />
      {{ error }}
      <button @click="error = ''"><X :size="16" /></button>
    </div>

    <div v-if="success" class="alert alert-success">
      <CheckCircle :size="18" />
      {{ success }}
      <button @click="success = ''"><X :size="16" /></button>
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon blue"><ShoppingCart /></div>
        <div>
          <span>Total Purchases</span>
          <h2>{{ totalPurchases }}</h2>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon orange"><Clock /></div>
        <div>
          <span>Ordered</span>
          <h2>{{ orderedCount }}</h2>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon purple"><PackageCheck /></div>
        <div>
          <span>Partially Received</span>
          <h2>{{ partialCount }}</h2>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon green"><CheckCircle /></div>
        <div>
          <span>Received</span>
          <h2>{{ receivedCount }}</h2>
        </div>
      </div>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <div class="search-box">
          <Search :size="18" />
          <input
            v-model="search"
            placeholder="Search purchase ID or supplier..."
          />
        </div>

        <select v-model="statusFilter">
          <option value="ALL">All Statuses</option>
          <option value="ORDERED">Ordered</option>
          <option value="PARTIALLY_RECEIVED">Partially Received</option>
          <option value="RECEIVED">Received</option>
          <option value="CANCELLED">Cancelled</option>
        </select>

        <button class="icon-btn" @click="loadData" title="Refresh">
          <RefreshCw :size="18" />
        </button>
      </div>

      <div v-if="loading" class="empty-state">
        <RefreshCw class="spin" :size="26" />
        <p>Loading purchases...</p>
      </div>

      <div v-else-if="filteredPurchases.length" class="table-wrapper">
        <table>
          <thead>
            <tr>
              <SortHeader :table="paging" column="id">Purchase ID</SortHeader>
              <SortHeader :table="paging" column="supplier">Supplier</SortHeader>
              <SortHeader :table="paging" column="items">Items</SortHeader>
              <SortHeader :table="paging" column="total">Total Amount</SortHeader>
              <SortHeader :table="paging" column="date">Date</SortHeader>
              <SortHeader :table="paging" column="status">Status</SortHeader>
              <th>Actions</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="purchase in paging.rows" :key="purchase.id">
              <td class="purchase-id">#{{ purchase.id }}</td>

              <td>
                <div class="supplier-cell">
                  <div class="mini-icon"><Truck :size="16" /></div>
                  <span>{{ purchase.supplier?.name || 'Unknown Supplier' }}</span>
                </div>
              </td>

              <td>{{ purchase.items?.length || 0 }} products</td>

              <td class="amount">
                {{ formatCurrency(purchase.totalAmount) }}
              </td>

              <td>{{ formatDate(purchase.createdAt) }}</td>

              <td>
                <span class="status-badge" :class="statusClass(purchase.status)">
                  {{ statusLabel(purchase.status) }}
                </span>
              </td>

              <td>
                <div class="actions">
                  <button
                    class="action-btn view"
                    title="View details"
                    @click="openDetails(purchase)"
                  >
                    <Eye :size="17" />
                  </button>

                  <button
                    v-if="['ORDERED', 'PARTIALLY_RECEIVED'].includes(purchase.status)"
                    class="action-btn receive"
                    title="Receive stock"
                    @click="openReceiveModal(purchase)"
                  >
                    <PackageCheck :size="17" />
                  </button>

                  <button
                    v-if="['ORDERED', 'PARTIALLY_RECEIVED'].includes(purchase.status)"
                    class="action-btn cancel"
                    title="Cancel purchase"
                    @click="cancelPurchase(purchase)"
                  >
                    <XCircle :size="17" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else class="empty-state">
        <ShoppingCart :size="34" />
        <h3>No purchases found</h3>
        <p>Create your first purchase order to get started.</p>
      </div>

      <TablePager :table="paging" />
    </div>

    <!-- Create Purchase Modal -->
    <div v-if="showCreateModal" class="modal-overlay" @click.self="showCreateModal = false">
      <div class="modal large-modal">
        <div class="modal-header">
          <div>
            <h2>Create Purchase Order</h2>
            <p>Add supplier and products to this purchase.</p>
          </div>
          <button class="close-btn" @click="showCreateModal = false"><X /></button>
        </div>

        <form @submit.prevent="createPurchase">
          <div class="form-group">
            <label>Supplier <span>*</span></label>
            <select v-model="form.supplierId" required>
              <option value="">Select supplier</option>
              <option
                v-for="supplier in suppliers"
                :key="supplier.id"
                :value="supplier.id"
              >
                {{ supplier.name }}
              </option>
            </select>
            <small v-if="!suppliers.length">No active suppliers found. Add a supplier first.</small>
          </div>

          <div class="section-heading">
            <h3>Purchase Items</h3>
            <button type="button" class="text-btn" @click="addItem">
              <Plus :size="16" /> Add Product
            </button>
          </div>

          <div
            v-for="(item, index) in form.items"
            :key="index"
            class="purchase-item-form"
          >
            <div class="form-group product-select">
              <label>Product</label>
              <select
                v-model="item.productId"
                required
                @change="onProductChange(item)"
              >
                <option value="">Select product</option>
                <option
                  v-for="product in products"
                  :key="product.id"
                  :value="product.id"
                >
                  {{ product.name }} ({{ product.sku }})
                </option>
              </select>
            </div>

            <div class="form-group quantity-field">
              <label>Quantity</label>
              <input v-model.number="item.quantity" type="number" min="1" required />
            </div>

            <div class="form-group cost-field">
              <label>Unit Cost (PKR)</label>
              <input
                v-model.number="item.unitCost"
                type="number"
                min="0"
                step="0.01"
                required
              />
            </div>

            <button
              type="button"
              class="remove-item-btn"
              :disabled="form.items.length === 1"
              @click="removeItem(index)"
              title="Remove item"
            >
              <Trash2 :size="17" />
            </button>
          </div>

          <div class="total-row">
            <span>Purchase Total</span>
            <strong>{{ formatCurrency(createTotal) }}</strong>
          </div>

          <div class="form-group">
            <label>Notes</label>
            <textarea
              v-model="form.notes"
              rows="3"
              placeholder="Optional purchase notes..."
            ></textarea>
          </div>

          <div class="modal-footer">
            <button type="button" class="secondary-btn" @click="showCreateModal = false">
              Cancel
            </button>
            <button type="submit" class="primary-btn" :disabled="saving || !suppliers.length || !products.length">
              {{ saving ? 'Creating...' : 'Create Purchase' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Purchase Details Modal -->
    <div v-if="showDetailsModal && selectedPurchase" class="modal-overlay" @click.self="showDetailsModal = false">
      <div class="modal large-modal">
        <div class="modal-header">
          <div>
            <h2>Purchase #{{ selectedPurchase.id }}</h2>
            <p>Purchase order details and receiving progress.</p>
          </div>
          <button class="close-btn" @click="showDetailsModal = false"><X /></button>
        </div>

        <div class="details-grid">
          <div>
            <span>Supplier</span>
            <strong>{{ selectedPurchase.supplier?.name || '—' }}</strong>
          </div>
          <div>
            <span>Order Date</span>
            <strong>{{ formatDate(selectedPurchase.createdAt) }}</strong>
          </div>
          <div>
            <span>Status</span>
            <strong>
              <span class="status-badge" :class="statusClass(selectedPurchase.status)">
                {{ statusLabel(selectedPurchase.status) }}
              </span>
            </strong>
          </div>
          <div>
            <span>Total Amount</span>
            <strong>{{ formatCurrency(selectedPurchase.totalAmount) }}</strong>
          </div>
        </div>

        <h3 class="detail-section-title">Products</h3>

        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Product</th>
                <th>Ordered</th>
                <th>Received</th>
                <th>Unit Cost</th>
                <th>Line Total</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in selectedPurchase.items || []" :key="item.id">
                <td>{{ item.product?.name || '—' }}</td>
                <td>{{ item.quantityOrdered }}</td>
                <td>{{ item.quantityReceived }}</td>
                <td>{{ formatCurrency(item.unitCost) }}</td>
                <td>{{ formatCurrency(item.lineTotal) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="selectedPurchase.notes" class="notes-box">
          <strong>Notes</strong>
          <p>{{ selectedPurchase.notes }}</p>
        </div>

        <div class="modal-footer">
          <button
            v-if="['ORDERED', 'PARTIALLY_RECEIVED'].includes(selectedPurchase.status)"
            class="secondary-btn danger-text"
            @click="cancelPurchase(selectedPurchase)"
          >
            <XCircle :size="16" /> Cancel Purchase
          </button>

          <button
            v-if="['ORDERED', 'PARTIALLY_RECEIVED'].includes(selectedPurchase.status)"
            class="primary-btn"
            @click="showDetailsModal = false; openReceiveModal(selectedPurchase)"
          >
            <PackageCheck :size="17" /> Receive Stock
          </button>

          <button class="secondary-btn" @click="showDetailsModal = false">
            Close
          </button>
        </div>
      </div>
    </div>

    <!-- Receive Stock Modal -->
    <div v-if="showReceiveModal && selectedPurchase" class="modal-overlay" @click.self="showReceiveModal = false">
      <div class="modal">
        <div class="modal-header">
          <div>
            <h2>Receive Stock</h2>
            <p>Purchase #{{ selectedPurchase.id }} — enter quantities received.</p>
          </div>
          <button class="close-btn" @click="showReceiveModal = false"><X /></button>
        </div>

        <div
          v-for="item in receiveItems"
          :key="item.itemId"
          class="receive-item"
        >
          <div>
            <strong>{{ item.productName }}</strong>
            <small>
              Ordered: {{ item.quantityOrdered }} ·
              Already received: {{ item.quantityReceived }} ·
              Remaining: {{ item.quantityOrdered - item.quantityReceived }}
            </small>
          </div>

          <div class="receive-input">
            <label>Receive</label>
            <input
              v-model.number="item.quantity"
              type="number"
              min="0"
              :max="item.quantityOrdered - item.quantityReceived"
            />
          </div>
        </div>

        <div v-if="!receiveItems.length" class="empty-state compact">
          All items have already been received.
        </div>

        <div class="modal-footer">
          <button class="secondary-btn" @click="showReceiveModal = false">
            Close
          </button>
          <button
            class="primary-btn"
            :disabled="saving || !receiveItems.length"
            @click="receivePurchase"
          >
            {{ saving ? 'Processing...' : 'Confirm Receiving' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.purchases-page {
  padding: 26px;
  color: #172033;
  min-width: 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 25px;
}

.page-header h1 {
  margin: 0 0 7px;
  font-size: 25px;
  font-weight: 700;
}

.page-header p {
  margin: 0;
  color: #778197;
  font-size: 14px;
}

.primary-btn,
.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 0;
  border-radius: 8px;
  padding: 11px 17px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.primary-btn {
  background: #2563eb;
  color: white;
}

.primary-btn:hover {
  background: #1d4ed8;
}

.primary-btn:disabled {
  opacity: .55;
  cursor: not-allowed;
}

.secondary-btn {
  background: #f1f5f9;
  color: #334155;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 22px;
}

.stat-card {
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 12px;
  padding: 19px;
  display: flex;
  align-items: center;
  gap: 14px;
}

.stat-icon {
  width: 43px;
  height: 43px;
  border-radius: 10px;
  display: grid;
  place-items: center;
}

.stat-icon.blue { background: #eaf1ff; color: #2563eb; }
.stat-icon.orange { background: #fff4e5; color: #ea8a16; }
.stat-icon.purple { background: #f2edff; color: #8054d6; }
.stat-icon.green { background: #e7f8ef; color: #16a05d; }

.stat-card span {
  color: #778197;
  font-size: 12px;
}

.stat-card h2 {
  font-size: 23px;
  margin: 4px 0 0;
}

.content-card {
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 12px;
  overflow: hidden;
}

.toolbar {
  padding: 17px;
  display: flex;
  gap: 12px;
  border-bottom: 1px solid #edf0f5;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 9px;
  border: 1px solid #e1e6ef;
  border-radius: 8px;
  padding: 0 12px;
  flex: 1;
  max-width: 390px;
  color: #8490a3;
}

.search-box input {
  width: 100%;
  border: 0;
  outline: 0;
  padding: 10px 0;
  font-size: 13px;
}

.toolbar select,
.form-group input,
.form-group select,
.form-group textarea,
.receive-input input {
  border: 1px solid #dfe5ee;
  border-radius: 8px;
  padding: 10px 12px;
  background: white;
  color: #263247;
  outline: none;
  font: inherit;
}

.toolbar select {
  min-width: 175px;
  font-size: 13px;
}

.icon-btn {
  border: 1px solid #e1e6ef;
  background: white;
  color: #64748b;
  border-radius: 8px;
  width: 39px;
  cursor: pointer;
}

.table-wrapper {
  width: 100%;
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  white-space: nowrap;
}

th {
  background: #f8fafc;
  color: #718096;
  font-size: 11px;
  text-transform: uppercase;
  letter-spacing: .4px;
  text-align: left;
  padding: 14px 17px;
  font-weight: 650;
}

td {
  padding: 15px 17px;
  border-top: 1px solid #edf0f5;
  font-size: 13px;
  color: #475569;
}

.purchase-id,
.amount {
  color: #172033;
  font-weight: 650;
}

.supplier-cell {
  display: flex;
  align-items: center;
  gap: 9px;
  color: #263247;
  font-weight: 600;
}

.mini-icon {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  background: #eff6ff;
  color: #2563eb;
}

.status-badge {
  display: inline-flex;
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 650;
}

.status-ordered { background: #fff4df; color: #a66a08; }
.status-partial { background: #f0eaff; color: #7444c6; }
.status-received { background: #e5f8ed; color: #15834c; }
.status-cancelled { background: #feecec; color: #c43d3d; }

.actions {
  display: flex;
  gap: 7px;
}

.action-btn {
  width: 31px;
  height: 31px;
  border: 0;
  border-radius: 7px;
  display: grid;
  place-items: center;
  cursor: pointer;
}

.action-btn.view { background: #eff6ff; color: #2563eb; }
.action-btn.receive { background: #e8f8ef; color: #159653; }
.action-btn.cancel { background: #fff0f0; color: #d14343; }

.empty-state {
  padding: 48px 20px;
  text-align: center;
  color: #8792a4;
}

.empty-state h3 {
  color: #334155;
  margin-bottom: 5px;
}

.empty-state p {
  font-size: 13px;
}

.empty-state.compact {
  padding: 25px 10px;
}

.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.alert {
  padding: 12px 15px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  gap: 9px;
  margin-bottom: 15px;
  font-size: 13px;
}

.alert button {
  margin-left: auto;
  border: 0;
  background: transparent;
  cursor: pointer;
}

.alert-error {
  background: #fff0f0;
  color: #bd3434;
}

.alert-success {
  background: #eaf8ef;
  color: #18834d;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(15, 23, 42, .52);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  overflow-y: auto;
}

.modal {
  width: 100%;
  max-width: 620px;
  max-height: 90vh;
  overflow-y: auto;
  background: white;
  border-radius: 13px;
  padding: 23px;
  box-shadow: 0 20px 60px rgba(0,0,0,.2);
}

.large-modal {
  max-width: 850px;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  gap: 15px;
  margin-bottom: 22px;
}

.modal-header h2 {
  margin: 0 0 6px;
  font-size: 20px;
}

.modal-header p {
  margin: 0;
  font-size: 13px;
  color: #8490a3;
}

.close-btn {
  border: 0;
  background: #f1f5f9;
  border-radius: 8px;
  width: 34px;
  height: 34px;
  cursor: pointer;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 16px;
}

.form-group label,
.receive-input label {
  color: #475569;
  font-size: 12px;
  font-weight: 650;
}

.form-group label span {
  color: #dc4545;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  font-size: 13px;
}

.form-group small {
  color: #8994a6;
  font-size: 11px;
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 21px 0 13px;
}

.section-heading h3,
.detail-section-title {
  margin: 0;
  font-size: 15px;
}

.text-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: transparent;
  border: 0;
  color: #2563eb;
  font-weight: 650;
  cursor: pointer;
  font-size: 12px;
}

.purchase-item-form {
  display: grid;
  grid-template-columns: minmax(180px, 2fr) 1fr 1.2fr 32px;
  gap: 10px;
  align-items: end;
  padding: 13px;
  border: 1px solid #e8edf4;
  border-radius: 9px;
  margin-bottom: 10px;
}

.purchase-item-form .form-group {
  margin: 0;
}

.remove-item-btn {
  height: 37px;
  border: 0;
  border-radius: 7px;
  background: #fff0f0;
  color: #d14343;
  cursor: pointer;
}

.remove-item-btn:disabled {
  opacity: .35;
  cursor: not-allowed;
}

.total-row {
  display: flex;
  justify-content: space-between;
  padding: 16px 3px;
  border-top: 1px solid #edf0f5;
  margin-top: 12px;
  font-size: 14px;
}

.total-row strong {
  font-size: 17px;
  color: #2563eb;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
  margin-top: 23px;
  padding-top: 17px;
  border-top: 1px solid #edf0f5;
}

.details-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
  background: #f8fafc;
  padding: 17px;
  border-radius: 9px;
  margin-bottom: 22px;
}

.details-grid div {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.details-grid div > span,
.details-grid div > strong {
  font-size: 12px;
}

.details-grid div > span {
  color: #8490a3;
}

.details-grid div > strong {
  color: #263247;
}

.detail-section-title {
  margin-bottom: 12px;
}

.notes-box {
  margin-top: 18px;
  padding: 14px;
  background: #f8fafc;
  border-radius: 8px;
  font-size: 13px;
}

.notes-box p {
  color: #64748b;
  margin-bottom: 0;
}

.receive-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
  padding: 15px 0;
  border-bottom: 1px solid #edf0f5;
}

.receive-item > div:first-child {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.receive-item strong {
  font-size: 13px;
}

.receive-item small {
  color: #8490a3;
  font-size: 11px;
}

.receive-input {
  display: flex;
  flex-direction: column;
  gap: 6px;
  width: 115px;
}

.receive-input input {
  width: 100%;
  box-sizing: border-box;
}

.danger-text {
  color: #c43d3d;
}

@media (max-width: 1000px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 650px) {
  .purchases-page {
    padding: 16px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .stats-grid {
    grid-template-columns: 1fr 1fr;
    gap: 9px;
  }

  .stat-card {
    padding: 12px;
    gap: 9px;
  }

  .stat-icon {
    width: 35px;
    height: 35px;
  }

  .toolbar {
    flex-wrap: wrap;
  }

  .search-box {
    max-width: none;
    flex-basis: 100%;
  }

  .purchase-item-form {
    grid-template-columns: 1fr 1fr;
  }

  .product-select {
    grid-column: 1 / -1;
  }

  .remove-item-btn {
    grid-column: 2;
    justify-self: end;
    width: 38px;
  }

  .details-grid {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
