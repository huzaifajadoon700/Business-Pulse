

<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  ShoppingCart, Plus, Search, RefreshCw, Eye,
  Pencil, Trash2, X, CalendarDays, User,
  Wallet, FileText, Minus, Package
} from 'lucide-vue-next'

import api from '../services/api'
import { useAuth } from '../stores/auth'

const { isAdmin } = useAuth()

const orders = ref([])
const customers = ref([])
const products = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const searchQuery = ref('')
const statusFilter = ref('All')

const showFormModal = ref(false)
const showDetailsModal = ref(false)

const editingOrder = ref(null)
const selectedOrder = ref(null)

const form = ref({
  customerId: '',
  orderDate: new Date().toISOString().split('T')[0],
  status: 'Pending',
  notes: '',
  items: []
})

const statuses = ['Pending', 'Processing', 'Completed', 'Cancelled']

const filteredOrders = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()

  return orders.value.filter(order => {
    const customerName = order.customer?.name?.toLowerCase() || ''

    const matchesSearch =
      !query ||
      String(order.id).includes(query) ||
      customerName.includes(query)

    const matchesStatus =
      statusFilter.value === 'All' ||
      order.status?.toLowerCase() === statusFilter.value.toLowerCase()

    return matchesSearch && matchesStatus
  })
})

const totalOrderValue = computed(() =>
  orders.value.reduce(
    (total, order) => total + Number(order.totalAmount || 0),
    0
  )
)

const formTotal = computed(() =>
  form.value.items.reduce((total, item) => {
    const product = getProduct(item.productId)
    return total + Number(product?.price || 0) * Number(item.quantity || 0)
  }, 0)
)

function formatCurrency(amount) {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 2
  }).format(Number(amount || 0))
}

function formatDate(date) {
  if (!date) return 'N/A'

  return new Date(date + 'T00:00:00').toLocaleDateString('en-PK', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  })
}

function statusClass(status) {
  return status?.toLowerCase() || 'pending'
}

function getProduct(productId) {
  return products.value.find(p => Number(p.id) === Number(productId))
}

function getOrderItems(order) {
  return order?.items || []
}

function getItemProductId(item) {
  return item.product?.id ?? item.productId ?? ''
}

function getItemProductName(item) {
  return item.product?.name || item.productName || 'Product'
}

function getItemSku(item) {
  return item.product?.sku || item.sku || ''
}

function getItemPrice(item) {
  return Number(item.unitPrice ?? item.product?.price ?? 0)
}

function getItemTotal(item) {
  return Number(item.lineTotal ?? getItemPrice(item) * Number(item.quantity || 0))
}

async function fetchData() {
  loading.value = true
  error.value = ''

  try {
    const [ordersResponse, customersResponse, productsResponse] =
      await Promise.all([
        api.get('/orders'),
        api.get('/customers'),
        api.get('/products/active')
      ])

    orders.value = ordersResponse.data
    customers.value = customersResponse.data
    products.value = productsResponse.data
  } catch (err) {
    console.error(err)
    error.value = err.response?.data?.message ||
      'Unable to load orders, customers or products.'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.value = {
    customerId: '',
    orderDate: new Date().toISOString().split('T')[0],
    status: 'Pending',
    notes: '',
    items: []
  }
}

function openAddModal() {
  editingOrder.value = null
  resetForm()
  error.value = ''
  showFormModal.value = true
}

function addItem() {
  form.value.items.push({
    productId: '',
    quantity: 1
  })
}

function removeItem(index) {
  form.value.items.splice(index, 1)
}

function updateProduct(index, productId) {
  form.value.items[index].productId = productId
}

function changeQuantity(item, amount) {
  const product = getProduct(item.productId)
  const maxStock = Number(product?.stockQuantity || 0)

  const nextQuantity = Number(item.quantity || 1) + amount

  if (nextQuantity < 1) return

  if (nextQuantity > maxStock) {
    error.value = `Only ${maxStock} units available for ${product?.name || 'this product'}.`
    return
  }

  error.value = ''
  item.quantity = nextQuantity
}

function openEditModal(order) {
  editingOrder.value = order

  form.value = {
    customerId: order.customer?.id || '',
    orderDate: order.orderDate || '',
    status: order.status || 'Pending',
    notes: order.notes || '',
    items: getOrderItems(order).map(item => ({
      productId: String(getItemProductId(item)),
      quantity: Number(item.quantity || 1)
    }))
  }

  error.value = ''
  showDetailsModal.value = false
  showFormModal.value = true
}

function closeFormModal() {
  showFormModal.value = false
  editingOrder.value = null
  error.value = ''
}

const isCancelling = computed(() =>
  Boolean(editingOrder.value) && form.value.status === 'Cancelled'
)

function validateForm() {
  if (!form.value.customerId) {
    error.value = 'Please select a customer.'
    return false
  }

  if (!form.value.items.length) {
    error.value = 'Please add at least one product.'
    return false
  }

  // Cancelling returns stock, so low stock must not block it
  if (isCancelling.value) return true

  for (const item of form.value.items) {
    const product = getProduct(item.productId)

    if (!product) {
      error.value = 'Please select a valid product for every order item.'
      return false
    }

    if (!Number.isInteger(Number(item.quantity)) || Number(item.quantity) < 1) {
      error.value = 'Product quantity must be at least 1.'
      return false
    }

    if (Number(item.quantity) > Number(product.stockQuantity || 0)) {
      error.value = `Insufficient stock for ${product.name}. Available: ${product.stockQuantity}.`
      return false
    }
  }

  return true
}

async function saveOrder() {
  error.value = ''

  if (!validateForm()) return

  const payload = {
    customerId: Number(form.value.customerId),
    orderDate: form.value.orderDate,
    status: form.value.status,
    notes: form.value.notes,
    items: form.value.items.map(item => ({
      productId: Number(item.productId),
      quantity: Number(item.quantity)
    }))
  }

  saving.value = true

  try {
    if (editingOrder.value) {
      await api.put(`/orders/${editingOrder.value.id}`, payload)
    } else {
      await api.post('/orders', payload)
    }

    closeFormModal()
    await fetchData()
  } catch (err) {
    console.error(err)
    error.value =
      err.response?.data?.message ||
      'Unable to save order. Please check product availability and order details.'
  } finally {
    saving.value = false
  }
}

function openDetailsModal(order) {
  selectedOrder.value = order
  showDetailsModal.value = true
}

function closeDetailsModal() {
  showDetailsModal.value = false
  selectedOrder.value = null
}

async function deleteOrder(order) {
  const confirmed = window.confirm(
    `Are you sure you want to delete order #${order.id}?`
  )

  if (!confirmed) return

  try {
    await api.delete(`/orders/${order.id}`)
    await fetchData()
  } catch (err) {
    console.error(err)
    error.value = err.response?.data?.message || 'Unable to delete order.'
  }
}

onMounted(fetchData)

const paging = useTable(filteredOrders, {
  id: 'id',
  customer: 'customer.name',
  items: (row) => getOrderItems(row).length,
  date: 'orderDate',
  amount: (row) => Number(row.totalAmount),
  status: 'status',
})
</script>

<template>
  <div class="orders-page">

    <div class="page-header">
      <div>
        <h1>Orders</h1>
        <p>Manage sales orders, products and stock workflow.</p>
      </div>

      <button
        class="primary-btn"
        @click="openAddModal"
        :disabled="customers.length === 0 || products.length === 0"
      >
        <Plus :size="18" />
        Add Order
      </button>
    </div>

    <div v-if="customers.length === 0 && !loading" class="info-message">
      Add at least one customer before creating an order.
    </div>

    <div v-if="products.length === 0 && !loading" class="info-message">
      Add active products before creating an order.
    </div>

    <div class="stats-grid">
      <div class="stats-card">
        <div class="stats-icon blue">
          <ShoppingCart :size="23" />
        </div>
        <div>
          <p>Total Orders</p>
          <h2>{{ orders.length }}</h2>
        </div>
      </div>

      <div class="stats-card">
        <div class="stats-icon green">
          <Wallet :size="23" />
        </div>
        <div>
          <p>Total Order Value</p>
          <h2>{{ formatCurrency(totalOrderValue) }}</h2>
        </div>
      </div>

      <div class="stats-card">
        <div class="stats-icon orange">
          <CalendarDays :size="23" />
        </div>
        <div>
          <p>Pending Orders</p>
          <h2>
            {{ orders.filter(o => o.status?.toLowerCase() === 'pending').length }}
          </h2>
        </div>
      </div>
    </div>

    <div class="toolbar">
      <div class="search-box">
        <Search :size="18" />
        <input
          v-model="searchQuery"
          placeholder="Search by order ID or customer..."
        />
      </div>

      <select v-model="statusFilter" class="status-filter">
        <option value="All">All Statuses</option>
        <option v-for="status in statuses" :key="status" :value="status">
          {{ status }}
        </option>
      </select>

      <button class="refresh-btn" @click="fetchData" :disabled="loading">
        <RefreshCw :size="17" />
        Refresh
      </button>
    </div>

    <div v-if="error && !showFormModal" class="error-message">
      {{ error }}
    </div>

    <div class="table-container">
      <div v-if="loading" class="state-message">
        Loading orders...
      </div>

      <div v-else-if="filteredOrders.length === 0" class="state-message">
        <ShoppingCart :size="35" />
        <h3>No orders found</h3>
        <p>Create an order or change your search filters.</p>
      </div>

      <table v-else>
        <thead>
          <tr>
            <SortHeader :table="paging" column="id">Order ID</SortHeader>
            <SortHeader :table="paging" column="customer">Customer</SortHeader>
            <SortHeader :table="paging" column="items">Products</SortHeader>
            <SortHeader :table="paging" column="date">Order Date</SortHeader>
            <SortHeader :table="paging" column="amount">Amount</SortHeader>
            <SortHeader :table="paging" column="status">Status</SortHeader>
            <th>Actions</th>
          </tr>
        </thead>

        <tbody>
          <tr v-for="order in paging.rows" :key="order.id">
            <td><strong>#{{ order.id }}</strong></td>

            <td>
              <div class="customer-cell">
                <div class="avatar">
                  {{ order.customer?.name?.charAt(0)?.toUpperCase() || '?' }}
                </div>
                <div>
                  <strong>{{ order.customer?.name || 'Unknown' }}</strong>
                  <span>{{ order.customer?.email || '' }}</span>
                </div>
              </div>
            </td>

            <td>
              {{ getOrderItems(order).length }} item(s)
            </td>

            <td>{{ formatDate(order.orderDate) }}</td>

            <td>
              <strong>{{ formatCurrency(order.totalAmount) }}</strong>
            </td>

            <td>
              <span class="status-badge" :class="statusClass(order.status)">
                {{ order.status }}
              </span>
            </td>

            <td>
              <div class="actions">
                <button class="action-btn view-btn" title="View order"
                  @click="openDetailsModal(order)">
                  <Eye :size="17" />
                </button>

                <button class="action-btn edit-btn" title="Edit order"
                  @click="openEditModal(order)">
                  <Pencil :size="17" />
                </button>

                <button v-if="isAdmin" class="action-btn delete-btn" title="Delete order"
                  @click="deleteOrder(order)">
                  <Trash2 :size="17" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <TablePager :table="paging" />

    <!-- Create / Edit Order -->
    <div v-if="showFormModal" class="modal-overlay" @click.self="closeFormModal">
      <div class="modal order-modal">
        <div class="modal-header">
          <div>
            <h2>{{ editingOrder ? 'Edit Order' : 'Create Order' }}</h2>
            <p>Add customer and products to this order.</p>
          </div>

          <button class="close-btn" @click="closeFormModal">
            <X :size="20" />
          </button>
        </div>

        <form @submit.prevent="saveOrder">

          <div class="form-group">
            <label>Customer *</label>
            <select v-model="form.customerId" required>
              <option value="" disabled>Select customer</option>
              <option v-for="customer in customers" :key="customer.id"
                :value="customer.id">
                {{ customer.name }} ({{ customer.email }})
              </option>
            </select>
          </div>

          <div class="form-group">
            <label>Order Date *</label>
            <input v-model="form.orderDate" type="date" required />
          </div>

          <div class="form-group">
            <label>Order Status *</label>
            <select v-model="form.status" required>
              <option v-for="status in statuses" :key="status" :value="status">
                {{ status }}
              </option>
            </select>
          </div>

          <div class="items-heading">
            <div>
              <h3>Order Products</h3>
              <p>Add one or more products.</p>
            </div>

            <button type="button" class="refresh-btn" @click="addItem">
              <Plus :size="16" />
              Add Product
            </button>
          </div>

          <div v-if="form.items.length === 0" class="empty-items">
            <Package :size="28" />
            <p>No products added yet.</p>
          </div>

          <div v-for="(item, index) in form.items" :key="index" class="order-item">
            <div class="item-top">
              <strong>Product {{ index + 1 }}</strong>
              <button type="button" class="remove-item-btn"
                @click="removeItem(index)">
                <Trash2 :size="16" />
                Remove
              </button>
            </div>

            <div class="form-group">
              <label>Select Product *</label>
              <select
                :value="item.productId"
                @change="updateProduct(index, $event.target.value)"
                :required="!isCancelling"
              >
                <option value="" disabled>Select product</option>
                <option
                  v-for="product in products"
                  :key="product.id"
                  :value="String(product.id)"
                  :disabled="Number(product.stockQuantity) <= 0"
                >
                  {{ product.name }} — {{ product.sku }}
                  (Stock: {{ product.stockQuantity }})
                </option>
              </select>
            </div>

            <div v-if="getProduct(item.productId)" class="item-product-info">
              <div>
                <span>Unit Price</span>
                <strong>{{ formatCurrency(getProduct(item.productId).price) }}</strong>
              </div>

              <div>
                <span>Available Stock</span>
                <strong>{{ getProduct(item.productId).stockQuantity }}</strong>
              </div>
            </div>

            <div class="quantity-row">
              <label>Quantity</label>

              <div class="quantity-control">
                <button type="button"
                  @click="changeQuantity(item, -1)">
                  <Minus :size="15" />
                </button>

                <input
                  v-model.number="item.quantity"
                  type="number"
                  min="1"
                  :max="isCancelling ? undefined : getProduct(item.productId)?.stockQuantity || 1"
                  required
                />

                <button type="button"
                  @click="changeQuantity(item, 1)">
                  <Plus :size="15" />
                </button>
              </div>
            </div>

            <div class="item-subtotal" v-if="getProduct(item.productId)">
              Subtotal:
              <strong>
                {{ formatCurrency(getProduct(item.productId).price * Number(item.quantity || 0)) }}
              </strong>
            </div>
          </div>

          <div class="order-total">
            <span>Estimated Order Total</span>
            <strong>{{ formatCurrency(formTotal) }}</strong>
          </div>

          <div class="form-group">
            <label>Notes</label>
            <textarea v-model="form.notes" rows="3"
              placeholder="Additional order information..."></textarea>
          </div>

          <p v-if="error" class="form-error">{{ error }}</p>

          <div class="modal-actions">
            <button type="button" class="cancel-btn" @click="closeFormModal">
              Cancel
            </button>

            <button type="submit" class="primary-btn" :disabled="saving">
              {{ saving ? 'Saving...' : editingOrder ? 'Update Order' : 'Create Order' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Order Details -->
    <div v-if="showDetailsModal && selectedOrder"
      class="modal-overlay" @click.self="closeDetailsModal">
      <div class="modal details-modal">
        <div class="modal-header">
          <div>
            <h2>Order #{{ selectedOrder.id }}</h2>
            <p>Order information and product breakdown.</p>
          </div>

          <button class="close-btn" @click="closeDetailsModal">
            <X :size="20" />
          </button>
        </div>

        <div class="detail-list">
          <div class="detail-item">
            <User :size="19" />
            <div>
              <span>Customer</span>
              <strong>{{ selectedOrder.customer?.name }}</strong>
            </div>
          </div>

          <div class="detail-item">
            <CalendarDays :size="19" />
            <div>
              <span>Order Date</span>
              <strong>{{ formatDate(selectedOrder.orderDate) }}</strong>
            </div>
          </div>

          <div class="detail-item">
            <ShoppingCart :size="19" />
            <div>
              <span>Status</span>
              <strong>{{ selectedOrder.status }}</strong>
            </div>
          </div>

          <div class="detail-item">
            <FileText :size="19" />
            <div>
              <span>Notes</span>
              <strong>{{ selectedOrder.notes || 'No notes available' }}</strong>
            </div>
          </div>
        </div>

        <h3 class="details-items-heading">Order Items</h3>

        <div v-if="getOrderItems(selectedOrder).length" class="details-items">
          <div v-for="(item, index) in getOrderItems(selectedOrder)"
            :key="item.id || index" class="details-product-row">
            <div>
              <strong>{{ getItemProductName(item) }}</strong>
              <span>{{ getItemSku(item) }}</span>
              <span>
                {{ item.quantity }} × {{ formatCurrency(getItemPrice(item)) }}
              </span>
            </div>

            <strong>{{ formatCurrency(getItemTotal(item)) }}</strong>
          </div>
        </div>

        <div v-else class="empty-items">
          No product details available for this historical order.
        </div>

        <div class="order-total">
          <span>Grand Total</span>
          <strong>{{ formatCurrency(selectedOrder.totalAmount) }}</strong>
        </div>

        <div class="modal-actions">
          <button class="cancel-btn" @click="closeDetailsModal">Close</button>

          <button class="primary-btn" @click="openEditModal(selectedOrder)">
            <Pencil :size="16" />
            Edit Order
          </button>
        </div>
      </div>
    </div>

  </div>
</template>

<style scoped>
.orders-page {
  padding: 28px;
  color: #1e293b;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
  margin-bottom: 25px;
}

.page-header h1 {
  font-size: 26px;
  margin: 0 0 7px;
}

.page-header p,
.modal-header p {
  color: #64748b;
  margin: 0;
  font-size: 14px;
}

.primary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: #2563eb;
  color: white;
  border: none;
  padding: 11px 17px;
  border-radius: 7px;
  cursor: pointer;
  font-weight: 600;
}

.primary-btn:hover {
  background: #1d4ed8;
}

.primary-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.info-message {
  background: #eff6ff;
  color: #1d4ed8;
  padding: 13px;
  border-radius: 7px;
  font-size: 13px;
  margin-bottom: 18px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 17px;
  margin-bottom: 24px;
}

.stats-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 19px;
}

.stats-icon {
  display: flex;
  padding: 13px;
  border-radius: 9px;
}

.stats-icon.blue {
  color: #2563eb;
  background: #eff6ff;
}

.stats-icon.green {
  color: #059669;
  background: #ecfdf5;
}

.stats-icon.orange {
  color: #d97706;
  background: #fffbeb;
}

.stats-card p {
  color: #64748b;
  font-size: 13px;
  margin: 0 0 5px;
}

.stats-card h2 {
  font-size: 21px;
  margin: 0;
}

.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 18px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 10px;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 7px;
  padding: 0 12px;
  width: 350px;
  color: #64748b;
}

.search-box input {
  border: none;
  outline: none;
  padding: 11px 0;
  width: 100%;
}

.status-filter {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 7px;
  padding: 10px;
  color: #334155;
}

.refresh-btn,
.cancel-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: white;
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  padding: 10px 15px;
  cursor: pointer;
  color: #334155;
}

.table-container {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  min-width: 850px;
}

th,
td {
  padding: 15px 18px;
  text-align: left;
  border-bottom: 1px solid #f1f5f9;
  font-size: 13px;
}

th {
  background: #f8fafc;
  color: #64748b;
  font-weight: 600;
}

td {
  color: #475569;
}

.customer-cell {
  display: flex;
  align-items: center;
  gap: 11px;
}

.customer-cell strong,
.customer-cell span {
  display: block;
}

.customer-cell strong {
  color: #1e293b;
  margin-bottom: 4px;
}

.customer-cell span {
  font-size: 12px;
  color: #64748b;
}

.avatar {
  width: 38px;
  height: 38px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #dbeafe;
  color: #1d4ed8;
  border-radius: 50%;
  font-weight: 700;
}

.status-badge {
  display: inline-block;
  padding: 5px 10px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 600;
}

.status-badge.pending {
  color: #b45309;
  background: #fef3c7;
}

.status-badge.processing {
  color: #1d4ed8;
  background: #dbeafe;
}

.status-badge.completed {
  color: #047857;
  background: #d1fae5;
}

.status-badge.cancelled {
  color: #b91c1c;
  background: #fee2e2;
}

.actions {
  display: flex;
  gap: 7px;
}

.action-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 7px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
}

.view-btn {
  color: #2563eb;
  background: #eff6ff;
}

.edit-btn {
  color: #d97706;
  background: #fffbeb;
}

.delete-btn {
  color: #dc2626;
  background: #fef2f2;
}

.state-message {
  min-height: 200px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 9px;
  color: #64748b;
}

.state-message h3,
.state-message p {
  margin: 0;
}

.error-message,
.form-error {
  color: #dc2626;
  background: #fef2f2;
  padding: 11px;
  border-radius: 6px;
  font-size: 13px;
  margin-bottom: 15px;
}

.form-error {
  margin: 0;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(15, 23, 42, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  overflow-y: auto;
}

.modal {
  background: white;
  border-radius: 12px;
  width: 100%;
  max-width: 500px;
  padding: 25px;
  max-height: 90vh;
  overflow-y: auto;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 22px;
}

.modal-header h2 {
  font-size: 20px;
  margin: 0 0 6px;
}

.close-btn {
  background: transparent;
  border: none;
  cursor: pointer;
  color: #64748b;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  margin-bottom: 7px;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  padding: 11px;
  font-family: inherit;
  font-size: 14px;
  outline: none;
  background: white;
}

.form-group input:focus,
.form-group select:focus,
.form-group textarea:focus {
  border-color: #2563eb;
}

.form-group textarea {
  resize: vertical;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}

.detail-list {
  display: grid;
  gap: 20px;
  padding: 10px 0;
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 13px;
  color: #2563eb;
}

.detail-item div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.detail-item span {
  font-size: 12px;
  color: #64748b;
}

.detail-item strong {
  font-size: 13px;
  color: #1e293b;
  overflow-wrap: anywhere;
}

@media (max-width: 850px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }

  .toolbar {
    flex-wrap: wrap;
  }
}

@media (max-width: 600px) {
  .orders-page {
    padding: 16px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .toolbar {
    flex-direction: column;
  }

  .search-box {
    width: auto;
  }

  .status-filter {
    width: 100%;
  }
}

.order-modal {
  max-width: 650px;
}

.items-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin: 25px 0 15px;
}

.items-heading h3,
.details-items-heading {
  margin: 0 0 5px;
  font-size: 16px;
  color: #1e293b;
}

.items-heading p {
  margin: 0;
  color: #64748b;
  font-size: 12px;
}

.order-item {
  border: 1px solid #e2e8f0;
  border-radius: 9px;
  padding: 15px;
  margin-bottom: 13px;
  background: #f8fafc;
}

.item-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.remove-item-btn {
  display: flex;
  align-items: center;
  gap: 5px;
  border: none;
  background: #fef2f2;
  color: #dc2626;
  padding: 7px 10px;
  border-radius: 6px;
  cursor: pointer;
}

.item-product-info {
  display: flex;
  justify-content: space-between;
  gap: 15px;
  padding: 10px;
  background: white;
  border-radius: 7px;
  margin-bottom: 15px;
}

.item-product-info div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.item-product-info span,
.quantity-row label {
  color: #64748b;
  font-size: 12px;
}

.item-product-info strong {
  font-size: 13px;
}

.quantity-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.quantity-control {
  display: flex;
  align-items: center;
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  overflow: hidden;
  background: white;
}

.quantity-control button {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border: none;
  background: #f1f5f9;
  cursor: pointer;
}

.quantity-control input {
  width: 55px;
  text-align: center;
  border: none;
  outline: none;
  padding: 7px 2px;
}

.item-subtotal {
  text-align: right;
  margin-top: 12px;
  color: #64748b;
  font-size: 13px;
}

.item-subtotal strong {
  color: #1e293b;
  margin-left: 5px;
}

.order-total {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #eff6ff;
  padding: 16px;
  border-radius: 8px;
  margin: 18px 0;
  color: #1e40af;
}

.order-total strong {
  font-size: 19px;
}

.empty-items {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 25px;
  color: #64748b;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  font-size: 13px;
  text-align: center;
}

.details-items-heading {
  margin: 20px 0 12px;
}

.details-items {
  display: grid;
  gap: 10px;
}

.details-product-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
  padding: 13px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.details-product-row div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.details-product-row span {
  font-size: 12px;
  color: #64748b;
}

.details-product-row > strong {
  white-space: nowrap;
  color: #1e293b;
}

</style>
