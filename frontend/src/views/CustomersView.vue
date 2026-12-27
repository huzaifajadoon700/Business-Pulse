
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  Users, Plus, Search, RefreshCw, Eye, Pencil,
  Trash2, X, Mail, Phone, Building2, MapPin,
  CalendarDays
} from 'lucide-vue-next'

import api from '../services/api'
import { useAuth } from '../stores/auth'

const { isAdmin } = useAuth()

const customers = ref([])
const loading = ref(false)
const error = ref('')
const searchQuery = ref('')

const showFormModal = ref(false)
const showDetailsModal = ref(false)
const editingCustomer = ref(null)
const selectedCustomer = ref(null)

const form = ref({
  name: '',
  email: '',
  phone: '',
  company: '',
  address: ''
})

const filteredCustomers = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()

  if (!query) return customers.value

  return customers.value.filter(customer =>
    customer.name?.toLowerCase().includes(query) ||
    customer.email?.toLowerCase().includes(query) ||
    customer.company?.toLowerCase().includes(query)
  )
})

async function fetchCustomers() {
  loading.value = true
  error.value = ''

  try {
    const response = await api.get('/customers')
    customers.value = response.data
  } catch (err) {
    error.value = 'Unable to load customers. Please try again.'
    console.error(err)
  } finally {
    loading.value = false
  }
}

function openAddModal() {
  editingCustomer.value = null

  form.value = {
    name: '',
    email: '',
    phone: '',
    company: '',
    address: ''
  }

  showFormModal.value = true
}

function openEditModal(customer) {
  editingCustomer.value = customer

  form.value = {
    name: customer.name || '',
    email: customer.email || '',
    phone: customer.phone || '',
    company: customer.company || '',
    address: customer.address || ''
  }

  showDetailsModal.value = false
  showFormModal.value = true
}

function closeFormModal() {
  showFormModal.value = false
  editingCustomer.value = null
}

async function saveCustomer() {
  error.value = ''

  try {
    if (editingCustomer.value) {
      await api.put(
        `/customers/${editingCustomer.value.id}`,
        form.value
      )
    } else {
      await api.post('/customers', form.value)
    }

    closeFormModal()
    await fetchCustomers()
  } catch (err) {
    console.error(err)

    if (err.response?.status === 409) {
      error.value = 'This email is already registered.'
    } else if (err.response?.data?.message) {
      error.value = err.response.data.message
    } else {
      error.value = 'Unable to save customer. Please try again.'
    }
  }
}

function openDetailsModal(customer) {
  selectedCustomer.value = customer
  showDetailsModal.value = true
}

function closeDetailsModal() {
  showDetailsModal.value = false
  selectedCustomer.value = null
}

async function deleteCustomer(customer) {
  const confirmed = window.confirm(
    `Are you sure you want to delete ${customer.name}?`
  )

  if (!confirmed) return

  try {
    await api.delete(`/customers/${customer.id}`)
    await fetchCustomers()
  } catch (err) {
    console.error(err)
    error.value = err.response?.data?.message || 'Unable to delete customer.'
  }
}

function formatDate(date) {
  if (!date) return 'N/A'

  return new Date(date + 'T00:00:00').toLocaleDateString(
    'en-US',
    {
      day: '2-digit',
      month: 'short',
      year: 'numeric'
    }
  )
}

onMounted(fetchCustomers)

const paging = useTable(filteredCustomers, {
  name: 'name',
  company: 'company',
  phone: 'phone',
  created: 'createdAt',
})
</script>

<template>
  <div class="customers-page">

    <div class="page-header">
      <div>
        <h1>Customers</h1>
        <p>Manage and organize your customer information.</p>
      </div>

      <button class="primary-btn" @click="openAddModal">
        <Plus :size="18" />
        Add Customer
      </button>
    </div>

    <div class="stats-card">
      <div class="stats-icon">
        <Users :size="24" />
      </div>

      <div>
        <p>Total Customers</p>
        <h2>{{ customers.length }}</h2>
      </div>
    </div>

    <div class="toolbar">
      <div class="search-box">
        <Search :size="18" />
        <input
          v-model="searchQuery"
          type="text"
          placeholder="Search by name, email or company..."
        />
      </div>

      <button
        class="refresh-btn"
        @click="fetchCustomers"
        :disabled="loading"
      >
        <RefreshCw :size="17" />
        Refresh
      </button>
    </div>

    <div v-if="error && !showFormModal" class="error-message">
      {{ error }}
    </div>

    <div class="table-container">
      <div v-if="loading" class="state-message">
        Loading customers...
      </div>

      <div
        v-else-if="filteredCustomers.length === 0"
        class="state-message"
      >
        <Users :size="35" />
        <h3>No customers found</h3>
        <p>Add a customer or try another search.</p>
      </div>

      <table v-else>
        <thead>
          <tr>
            <SortHeader :table="paging" column="name">Customer</SortHeader>
            <SortHeader :table="paging" column="company">Company</SortHeader>
            <SortHeader :table="paging" column="phone">Phone</SortHeader>
            <SortHeader :table="paging" column="created">Created Date</SortHeader>
            <th>Actions</th>
          </tr>
        </thead>

        <tbody>
          <tr
            v-for="customer in paging.rows"
            :key="customer.id"
          >
            <td>
              <div class="customer-cell">
                <div class="avatar">
                  {{ customer.name?.charAt(0)?.toUpperCase() }}
                </div>

                <div>
                  <strong>{{ customer.name }}</strong>
                  <span>{{ customer.email }}</span>
                </div>
              </div>
            </td>

            <td>{{ customer.company || 'N/A' }}</td>
            <td>{{ customer.phone || 'N/A' }}</td>
            <td>{{ formatDate(customer.createdAt) }}</td>

            <td>
              <div class="actions">
                <button
                  class="action-btn view-btn"
                  title="View customer"
                  @click="openDetailsModal(customer)"
                >
                  <Eye :size="17" />
                </button>

                <button
                  class="action-btn edit-btn"
                  title="Edit customer"
                  @click="openEditModal(customer)"
                >
                  <Pencil :size="17" />
                </button>

                <button
                  v-if="isAdmin"
                  class="action-btn delete-btn"
                  title="Delete customer"
                  @click="deleteCustomer(customer)"
                >
                  <Trash2 :size="17" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <TablePager :table="paging" />

    <!-- Add / Edit Customer Modal -->
    <div
      v-if="showFormModal"
      class="modal-overlay"
      @click.self="closeFormModal"
    >
      <div class="modal">
        <div class="modal-header">
          <div>
            <h2>
              {{ editingCustomer ? 'Edit Customer' : 'Add Customer' }}
            </h2>
            <p>Enter the customer information below.</p>
          </div>

          <button class="close-btn" @click="closeFormModal">
            <X :size="20" />
          </button>
        </div>

        <form @submit.prevent="saveCustomer">
          <div class="form-group">
            <label>Customer Name *</label>
            <input
              v-model="form.name"
              type="text"
              placeholder="Enter full name"
              required
            />
          </div>

          <div class="form-group">
            <label>Email Address *</label>
            <input
              v-model="form.email"
              type="email"
              placeholder="example@email.com"
              required
            />
          </div>

          <div class="form-group">
            <label>Phone Number</label>
            <input
              v-model="form.phone"
              type="text"
              placeholder="Enter phone number"
            />
          </div>

          <div class="form-group">
            <label>Company</label>
            <input
              v-model="form.company"
              type="text"
              placeholder="Enter company name"
            />
          </div>

          <div class="form-group">
            <label>Address</label>
            <textarea
              v-model="form.address"
              placeholder="Enter customer address"
              rows="3"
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
              {{ editingCustomer ? 'Update Customer' : 'Save Customer' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Customer Details Modal -->
    <div
      v-if="showDetailsModal && selectedCustomer"
      class="modal-overlay"
      @click.self="closeDetailsModal"
    >
      <div class="modal details-modal">
        <div class="modal-header">
          <div>
            <h2>Customer Details</h2>
            <p>Complete customer profile.</p>
          </div>

          <button class="close-btn" @click="closeDetailsModal">
            <X :size="20" />
          </button>
        </div>

        <div class="profile-top">
          <div class="profile-avatar">
            {{ selectedCustomer.name?.charAt(0)?.toUpperCase() }}
          </div>

          <h2>{{ selectedCustomer.name }}</h2>
          <p>{{ selectedCustomer.company || 'Individual Customer' }}</p>
        </div>

        <div class="detail-list">
          <div class="detail-item">
            <Mail :size="18" />
            <div>
              <span>Email</span>
              <strong>{{ selectedCustomer.email }}</strong>
            </div>
          </div>

          <div class="detail-item">
            <Phone :size="18" />
            <div>
              <span>Phone</span>
              <strong>{{ selectedCustomer.phone || 'N/A' }}</strong>
            </div>
          </div>

          <div class="detail-item">
            <Building2 :size="18" />
            <div>
              <span>Company</span>
              <strong>{{ selectedCustomer.company || 'N/A' }}</strong>
            </div>
          </div>

          <div class="detail-item">
            <MapPin :size="18" />
            <div>
              <span>Address</span>
              <strong>{{ selectedCustomer.address || 'N/A' }}</strong>
            </div>
          </div>

          <div class="detail-item">
            <CalendarDays :size="18" />
            <div>
              <span>Customer Since</span>
              <strong>{{ formatDate(selectedCustomer.createdAt) }}</strong>
            </div>
          </div>
        </div>

        <div class="modal-actions">
          <button class="cancel-btn" @click="closeDetailsModal">
            Close
          </button>

          <button
            class="primary-btn"
            @click="openEditModal(selectedCustomer)"
          >
            <Pencil :size="16" />
            Edit Customer
          </button>
        </div>
      </div>
    </div>

  </div>
</template>

<style scoped>
.customers-page {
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

.stats-card {
  display: flex;
  align-items: center;
  gap: 15px;
  background: white;
  border: 1px solid #e2e8f0;
  padding: 20px;
  border-radius: 10px;
  width: fit-content;
  min-width: 210px;
  margin-bottom: 24px;
}

.stats-icon {
  display: flex;
  padding: 13px;
  border-radius: 9px;
  color: #2563eb;
  background: #eff6ff;
}

.stats-card p {
  color: #64748b;
  font-size: 13px;
  margin: 0 0 5px;
}

.stats-card h2 {
  font-size: 24px;
  margin: 0;
}

.toolbar {
  display: flex;
  justify-content: space-between;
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
  width: 380px;
  color: #64748b;
}

.search-box input {
  border: none;
  outline: none;
  padding: 11px 0;
  width: 100%;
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

.refresh-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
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
  min-width: 750px;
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

.avatar,
.profile-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #dbeafe;
  color: #1d4ed8;
  border-radius: 50%;
  font-weight: 700;
}

.avatar {
  width: 38px;
  height: 38px;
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
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  padding: 11px;
  font-family: inherit;
  font-size: 14px;
  outline: none;
}

.form-group input:focus,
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

.profile-top {
  text-align: center;
  padding: 10px 0 22px;
  border-bottom: 1px solid #e2e8f0;
}

.profile-avatar {
  width: 65px;
  height: 65px;
  margin: auto auto 12px;
  font-size: 25px;
}

.profile-top h2 {
  margin: 0 0 5px;
  font-size: 19px;
}

.profile-top p {
  margin: 0;
  color: #64748b;
  font-size: 13px;
}

.detail-list {
  display: grid;
  gap: 18px;
  padding: 22px 0;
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

@media (max-width: 650px) {
  .customers-page {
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

  .refresh-btn {
    align-self: flex-start;
  }
}
</style>
