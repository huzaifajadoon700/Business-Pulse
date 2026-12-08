
<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  ShoppingCart, Plus, Search, RefreshCw, Eye,
  Pencil, Trash2, X, CalendarDays, User,
  Wallet, FileText
} from 'lucide-vue-next'

import api from '../services/api'

const orders = ref([])
const customers = ref([])
const loading = ref(false)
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
  totalAmount: '',
  status: 'Pending',
  notes: ''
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

function formatCurrency(amount) {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 0
  }).format(Number(amount || 0))
}

function formatDate(date) {
  if (!date) return 'N/A'

  return new Date(date + 'T00:00:00').toLocaleDateString(
    'en-PK',
    {
      day: '2-digit',
      month: 'short',
      year: 'numeric'
    }
  )
}

function statusClass(status) {
  return status?.toLowerCase() || 'pending'
}

async function fetchData() {
  loading.value = true
  error.value = ''

  try {
    const [ordersResponse, customersResponse] = await Promise.all([
      api.get('/orders'),
      api.get('/customers')
    ])

    orders.value = ordersResponse.data
    customers.value = customersResponse.data
  } catch (err) {
    console.error(err)
    error.value = 'Unable to load orders or customers.'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.value = {
    customerId: '',
    orderDate: new Date().toISOString().split('T')[0],
    totalAmount: '',
    status: 'Pending',
    notes: ''
  }
}

function openAddModal() {
  editingOrder.value = null
  resetForm()
  showFormModal.value = true
}

function openEditModal(order) {
  editingOrder.value = order

  form.value = {
    customerId: order.customer?.id || '',
    orderDate: order.orderDate || '',
    totalAmount: order.totalAmount || '',
    status: order.status || 'Pending',
    notes: order.notes || ''
  }

  showDetailsModal.value = false
  showFormModal.value = true
}

function closeFormModal() {
  showFormModal.value = false
  editingOrder.value = null
}

async function saveOrder() {
  error.value = ''

  const payload = {
    customer: {
      id: Number(form.value.customerId)
    },
    orderDate: form.value.orderDate,
    totalAmount: Number(form.value.totalAmount),
    status: form.value.status,
    notes: form.value.notes
  }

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
      'Unable to save order. Please check the information.'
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
    error.value = 'Unable to delete order.'
  }
}

onMounted(fetchData)
</script>

<template>
  <div class="orders-page">

    <!-- Page Header -->
    <div class="page-header">
      <div>
        <h1>Orders</h1>
        <p>Manage and track your business orders.</p>
      </div>

      <button
        class="primary-btn"
        @click="openAddModal"
        :disabled="customers.length === 0"
      >
        <Plus :size="18" />
        Add Order
      </button>
    </div>

    <div v-if="customers.length === 0 && !loading" class="info-message">
      Add at least one customer before creating an order.
    </div>

    <!-- Statistics -->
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

    <!-- Toolbar -->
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
        <option
          v-for="status in statuses"
          :key="status"
          :value="status"
        >
          {{ status }}
        </option>
      </select>

      <button
        class="refresh-btn"
        @click="fetchData"
        :disabled="loading"
      >
        <RefreshCw :size="17" />
        Refresh
      </button>
    </div>

    <div v-if="error && !showFormModal" class="error-message">
      {{ error }}
    </div>

    <!-- Orders Table -->
    <div class="table-container">
      <div v-if="loading" class="state-message">
        Loading orders...
      </div>

      <div
        v-else-if="filteredOrders.length === 0"
        class="state-message"
      >
        <ShoppingCart :size="35" />
        <h3>No orders found</h3>
        <p>Create an order or change your search filters.</p>
      </div>

      <table v-else>
        <thead>
          <tr>
            <th>Order ID</th>
            <th>Customer</th>
            <th>Order Date</th>
            <th>Amount</th>
            <th>Status</th>
            <th>Actions</th>
          </tr>
        </thead>

        <tbody>
          <tr v-for="order in filteredOrders" :key="order.id">
            <td>
              <strong>#{{ order.id }}</strong>
            </td>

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
                <button
                  class="action-btn view-btn"
                  title="View order"
                  @click="openDetailsModal(order)"
                >
                  <Eye :size="17" />
                </button>

                <button
                  class="action-btn edit-btn"
                  title="Edit order"
                  @click="openEditModal(order)"
                >
                  <Pencil :size="17" />
                </button>

                <button
                  class="action-btn delete-btn"
                  title="Delete order"
                  @click="deleteOrder(order)"
                >
                  <Trash2 :size="17" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Add / Edit Modal -->
    <div
      v-if="showFormModal"
      class="modal-overlay"
      @click.self="closeFormModal"
    >
      <div class="modal">
        <div class="modal-header">
          <div>
            <h2>{{ editingOrder ? 'Edit Order' : 'Create Order' }}</h2>
            <p>Enter the order information below.</p>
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
              <option
                v-for="customer in customers"
                :key="customer.id"
                :value="customer.id"
              >
                {{ customer.name }} ({{ customer.email }})
              </option>
            </select>
          </div>

          <div class="form-group">
            <label>Order Date *</label>
            <input
              v-model="form.orderDate"
              type="date"
              required
            />
          </div>

          <div class="form-group">
            <label>Total Amount (PKR) *</label>
            <input
              v-model.number="form.totalAmount"
              type="number"
              min="0.01"
              step="0.01"
              placeholder="Enter amount"
              required
            />
          </div>

          <div class="form-group">
            <label>Order Status *</label>
            <select v-model="form.status" required>
              <option
                v-for="status in statuses"
                :key="status"
                :value="status"
              >
                {{ status }}
              </option>
            </select>
          </div>

          <div class="form-group">
            <label>Notes</label>
            <textarea
              v-model="form.notes"
              rows="3"
              placeholder="Additional order information..."
            ></textarea>
          </div>

          <p v-if="error" class="form-error">{{ error }}</p>

          <div class="modal-actions">
            <button
              type="button"
              class="cancel-btn"
              @click="closeFormModal"
            >
              Cancel
            </button>

            <button type="submit" class="primary-btn">
              {{ editingOrder ? 'Update Order' : 'Create Order' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Order Details Modal -->
    <div
      v-if="showDetailsModal && selectedOrder"
      class="modal-overlay"
      @click.self="closeDetailsModal"
    >
      <div class="modal details-modal">
        <div class="modal-header">
          <div>
            <h2>Order #{{ selectedOrder.id }}</h2>
            <p>Order information and customer details.</p>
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
            <Wallet :size="19" />
            <div>
              <span>Total Amount</span>
              <strong>{{ formatCurrency(selectedOrder.totalAmount) }}</strong>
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

        <div class="modal-actions">
          <button class="cancel-btn" @click="closeDetailsModal">
            Close
          </button>

          <button
            class="primary-btn"
            @click="openEditModal(selectedOrder)"
          >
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
</style>
