
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  Users, Plus, Search, RefreshCw, Eye, Pencil,
  X, Mail, Phone, MapPin, Building2, Power,
} from 'lucide-vue-next'

import supplierService from '../services/supplierService'

const suppliers = ref([])
const loading = ref(false)
const error = ref('')
const searchQuery = ref('')

const showForm = ref(false)
const showDetails = ref(false)
const editingSupplier = ref(null)
const selectedSupplier = ref(null)

const form = ref({
  name: '',
  contactPerson: '',
  email: '',
  phone: '',
  address: '',
  notes: '',
})

const filteredSuppliers = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()

  if (!query) return suppliers.value

  return suppliers.value.filter(supplier =>
    supplier.name?.toLowerCase().includes(query) ||
    supplier.contactPerson?.toLowerCase().includes(query) ||
    supplier.email?.toLowerCase().includes(query) ||
    supplier.phone?.toLowerCase().includes(query)
  )
})

const activeCount = computed(() =>
  suppliers.value.filter(s => s.active).length
)

function getErrorMessage(err, fallback) {
  return err.response?.data?.message || fallback
}

async function fetchSuppliers() {
  loading.value = true
  error.value = ''

  try {
    const response = await supplierService.getAll()
    suppliers.value = response.data
  } catch (err) {
    error.value = getErrorMessage(err, 'Unable to load suppliers.')
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.value = {
    name: '',
    contactPerson: '',
    email: '',
    phone: '',
    address: '',
    notes: '',
  }
}

function openAddModal() {
  editingSupplier.value = null
  resetForm()
  error.value = ''
  showForm.value = true
}

function openEditModal(supplier) {
  editingSupplier.value = supplier

  form.value = {
    name: supplier.name || '',
    contactPerson: supplier.contactPerson || '',
    email: supplier.email || '',
    phone: supplier.phone || '',
    address: supplier.address || '',
    notes: supplier.notes || '',
  }

  showDetails.value = false
  error.value = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
  editingSupplier.value = null
  error.value = ''
}

async function saveSupplier() {
  error.value = ''

  try {
    if (editingSupplier.value) {
      await supplierService.update(
        editingSupplier.value.id,
        form.value
      )
    } else {
      await supplierService.create(form.value)
    }

    closeForm()
    await fetchSuppliers()
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Unable to save supplier. Please try again.'
    )
  }
}

function openDetails(supplier) {
  selectedSupplier.value = supplier
  showDetails.value = true
}

function closeDetails() {
  showDetails.value = false
  selectedSupplier.value = null
}

async function toggleStatus(supplier) {
  const action = supplier.active ? 'deactivate' : 'activate'

  const confirmed = window.confirm(
    `Are you sure you want to ${action} ${supplier.name}?`
  )

  if (!confirmed) return

  error.value = ''

  try {
    if (supplier.active) {
      await supplierService.deactivate(supplier.id)
    } else {
      await supplierService.activate(supplier.id)
    }

    await fetchSuppliers()
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Unable to update supplier status.'
    )
  }
}

onMounted(fetchSuppliers)

const paging = useTable(filteredSuppliers, {
  name: 'name',
  contact: 'contactPerson',
  phone: 'phone',
  email: 'email',
  status: (row) => (row.active ? 'Active' : 'Inactive'),
})
</script>

<template>
  <div class="suppliers-page">
    <div class="page-header">
      <div>
        <h1>Suppliers</h1>
        <p>Manage your suppliers and business relationships.</p>
      </div>

      <button class="primary-btn" @click="openAddModal">
        <Plus :size="18" />
        Add Supplier
      </button>
    </div>

    <div class="stats-row">
      <div class="stats-card">
        <div class="stats-icon"><Users :size="23" /></div>
        <div>
          <p>Total Suppliers</p>
          <h2>{{ suppliers.length }}</h2>
        </div>
      </div>

      <div class="stats-card">
        <div class="stats-icon active-icon"><Power :size="23" /></div>
        <div>
          <p>Active Suppliers</p>
          <h2>{{ activeCount }}</h2>
        </div>
      </div>
    </div>

    <div class="toolbar">
      <div class="search-box">
        <Search :size="18" />
        <input
          v-model="searchQuery"
          placeholder="Search suppliers..."
        />
      </div>

      <button class="refresh-btn" @click="fetchSuppliers" :disabled="loading">
        <RefreshCw :size="17" />
        Refresh
      </button>
    </div>

    <div v-if="error && !showForm" class="error-message">
      {{ error }}
    </div>

    <div class="table-container">
      <div v-if="loading" class="state-message">Loading suppliers...</div>

      <div v-else-if="filteredSuppliers.length === 0" class="state-message">
        <Users :size="35" />
        <h3>No suppliers found</h3>
        <p>Add a supplier or try another search.</p>
      </div>

      <table v-else>
        <thead>
          <tr>
            <SortHeader :table="paging" column="name">Supplier</SortHeader>
            <SortHeader :table="paging" column="contact">Contact Person</SortHeader>
            <SortHeader :table="paging" column="phone">Phone</SortHeader>
            <SortHeader :table="paging" column="email">Email</SortHeader>
            <SortHeader :table="paging" column="status">Status</SortHeader>
            <th>Actions</th>
          </tr>
        </thead>

        <tbody>
          <tr v-for="supplier in paging.rows" :key="supplier.id">
            <td>
              <div class="supplier-cell">
                <div class="avatar">
                  {{ supplier.name?.charAt(0)?.toUpperCase() }}
                </div>
                <strong>{{ supplier.name }}</strong>
              </div>
            </td>
            <td>{{ supplier.contactPerson || 'N/A' }}</td>
            <td>{{ supplier.phone || 'N/A' }}</td>
            <td>{{ supplier.email || 'N/A' }}</td>
            <td>
              <span :class="['status', supplier.active ? 'active' : 'inactive']">
                {{ supplier.active ? 'Active' : 'Inactive' }}
              </span>
            </td>
            <td>
              <div class="actions">
                <button class="action-btn view-btn" title="View" @click="openDetails(supplier)">
                  <Eye :size="17" />
                </button>
                <button
                  class="action-btn edit-btn"
                  title="Edit"
                  :disabled="!supplier.active"
                  @click="openEditModal(supplier)"
                >
                  <Pencil :size="17" />
                </button>
                <button
                  class="action-btn status-btn"
                  :title="supplier.active ? 'Deactivate' : 'Activate'"
                  @click="toggleStatus(supplier)"
                >
                  <Power :size="17" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <TablePager :table="paging" />

    <!-- Add / Edit -->
    <div v-if="showForm" class="modal-overlay" @click.self="closeForm">
      <div class="modal">
        <div class="modal-header">
          <div>
            <h2>{{ editingSupplier ? 'Edit Supplier' : 'Add Supplier' }}</h2>
            <p>Enter supplier information.</p>
          </div>
          <button class="close-btn" @click="closeForm"><X /></button>
        </div>

        <form @submit.prevent="saveSupplier">
          <div class="form-group">
            <label>Supplier Name *</label>
            <input v-model="form.name" required maxlength="150" />
          </div>

          <div class="form-group">
            <label>Contact Person</label>
            <input v-model="form.contactPerson" maxlength="150" />
          </div>

          <div class="form-group">
            <label>Email</label>
            <input v-model="form.email" type="email" maxlength="150" />
          </div>

          <div class="form-group">
            <label>Phone</label>
            <input v-model="form.phone" maxlength="30" />
          </div>

          <div class="form-group">
            <label>Address</label>
            <textarea v-model="form.address" rows="2" maxlength="500"></textarea>
          </div>

          <div class="form-group">
            <label>Notes</label>
            <textarea v-model="form.notes" rows="3" maxlength="1000"></textarea>
          </div>

          <p v-if="error" class="form-error">{{ error }}</p>

          <div class="modal-actions">
            <button type="button" class="cancel-btn" @click="closeForm">
              Cancel
            </button>
            <button type="submit" class="primary-btn">
              {{ editingSupplier ? 'Update Supplier' : 'Save Supplier' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Details -->
    <div
      v-if="showDetails && selectedSupplier"
      class="modal-overlay"
      @click.self="closeDetails"
    >
      <div class="modal">
        <div class="modal-header">
          <div>
            <h2>Supplier Details</h2>
            <p>Complete supplier profile.</p>
          </div>
          <button class="close-btn" @click="closeDetails"><X /></button>
        </div>

        <div class="profile-top">
          <div class="profile-avatar">
            {{ selectedSupplier.name?.charAt(0)?.toUpperCase() }}
          </div>
          <h2>{{ selectedSupplier.name }}</h2>
          <span :class="['status', selectedSupplier.active ? 'active' : 'inactive']">
            {{ selectedSupplier.active ? 'Active' : 'Inactive' }}
          </span>
        </div>

        <div class="detail-list">
          <div class="detail-item">
            <Users :size="18" />
            <div><span>Contact Person</span><strong>{{ selectedSupplier.contactPerson || 'N/A' }}</strong></div>
          </div>
          <div class="detail-item">
            <Mail :size="18" />
            <div><span>Email</span><strong>{{ selectedSupplier.email || 'N/A' }}</strong></div>
          </div>
          <div class="detail-item">
            <Phone :size="18" />
            <div><span>Phone</span><strong>{{ selectedSupplier.phone || 'N/A' }}</strong></div>
          </div>
          <div class="detail-item">
            <MapPin :size="18" />
            <div><span>Address</span><strong>{{ selectedSupplier.address || 'N/A' }}</strong></div>
          </div>
          <div class="detail-item">
            <Building2 :size="18" />
            <div><span>Notes</span><strong>{{ selectedSupplier.notes || 'N/A' }}</strong></div>
          </div>
        </div>

        <div class="modal-actions">
          <button class="cancel-btn" @click="closeDetails">Close</button>
          <button
            v-if="selectedSupplier.active"
            class="primary-btn"
            @click="openEditModal(selectedSupplier)"
          >
            <Pencil :size="16" /> Edit Supplier
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.suppliers-page { padding: 28px; color: #1e293b; }
.page-header { display:flex; justify-content:space-between; align-items:center; gap:15px; margin-bottom:25px; }
.page-header h1 { font-size:26px; margin:0 0 7px; }
.page-header p, .modal-header p { color:#64748b; margin:0; font-size:14px; }
.primary-btn { display:inline-flex; align-items:center; justify-content:center; gap:8px; background:#2563eb; color:white; border:none; padding:11px 17px; border-radius:7px; cursor:pointer; font-weight:600; }
.primary-btn:hover { background:#1d4ed8; }
.stats-row { display:flex; gap:15px; margin-bottom:24px; flex-wrap:wrap; }
.stats-card { display:flex; align-items:center; gap:15px; background:white; border:1px solid #e2e8f0; padding:18px 20px; border-radius:10px; min-width:200px; }
.stats-icon { display:flex; padding:13px; border-radius:9px; color:#2563eb; background:#eff6ff; }
.active-icon { color:#059669; background:#ecfdf5; }
.stats-card p { color:#64748b; font-size:13px; margin:0 0 5px; }
.stats-card h2 { font-size:24px; margin:0; }
.toolbar { display:flex; justify-content:space-between; gap:12px; margin-bottom:18px; }
.search-box { display:flex; align-items:center; gap:10px; background:white; border:1px solid #e2e8f0; border-radius:7px; padding:0 12px; width:380px; color:#64748b; }
.search-box input { border:none; outline:none; padding:11px 0; width:100%; }
.refresh-btn,.cancel-btn { display:inline-flex; align-items:center; justify-content:center; gap:8px; background:white; border:1px solid #cbd5e1; border-radius:7px; padding:10px 15px; cursor:pointer; color:#334155; }
.table-container { background:white; border:1px solid #e2e8f0; border-radius:10px; overflow-x:auto; }
table { width:100%; border-collapse:collapse; min-width:850px; }
th,td { padding:15px 18px; text-align:left; border-bottom:1px solid #f1f5f9; font-size:13px; }
th { background:#f8fafc; color:#64748b; font-weight:600; }
td { color:#475569; }
.supplier-cell { display:flex; align-items:center; gap:11px; }
.supplier-cell strong { color:#1e293b; }
.avatar,.profile-avatar { display:flex; align-items:center; justify-content:center; background:#dbeafe; color:#1d4ed8; border-radius:50%; font-weight:700; }
.avatar { width:38px; height:38px; }
.status { display:inline-block; padding:5px 9px; border-radius:20px; font-size:11px; font-weight:700; }
.status.active { background:#dcfce7; color:#15803d; }
.status.inactive { background:#fee2e2; color:#b91c1c; }
.actions { display:flex; gap:7px; }
.action-btn { display:flex; align-items:center; justify-content:center; padding:7px; border:none; border-radius:6px; cursor:pointer; }
.action-btn:disabled { opacity:.4; cursor:not-allowed; }
.view-btn { color:#2563eb; background:#eff6ff; }
.edit-btn { color:#d97706; background:#fffbeb; }
.status-btn { color:#64748b; background:#f1f5f9; }
.state-message { min-height:200px; display:flex; flex-direction:column; justify-content:center; align-items:center; gap:9px; color:#64748b; }
.state-message h3,.state-message p { margin:0; }
.error-message,.form-error { color:#dc2626; background:#fef2f2; padding:11px; border-radius:6px; font-size:13px; margin-bottom:15px; }
.form-error { margin:0; }
.modal-overlay { position:fixed; inset:0; z-index:1000; background:rgba(15,23,42,.55); display:flex; align-items:center; justify-content:center; padding:20px; overflow-y:auto; }
.modal { background:white; border-radius:12px; width:100%; max-width:500px; padding:25px; max-height:90vh; overflow-y:auto; }
.modal-header { display:flex; justify-content:space-between; align-items:flex-start; margin-bottom:22px; }
.modal-header h2 { font-size:20px; margin:0 0 6px; }
.close-btn { background:transparent; border:none; cursor:pointer; color:#64748b; }
.form-group { margin-bottom:16px; }
.form-group label { display:block; margin-bottom:7px; font-size:13px; font-weight:600; color:#334155; }
.form-group input,.form-group textarea { width:100%; box-sizing:border-box; border:1px solid #cbd5e1; border-radius:7px; padding:11px; font-family:inherit; font-size:14px; outline:none; }
.form-group input:focus,.form-group textarea:focus { border-color:#2563eb; }
.form-group textarea { resize:vertical; }
.modal-actions { display:flex; justify-content:flex-end; gap:10px; margin-top:22px; }
.profile-top { text-align:center; padding:10px 0 22px; border-bottom:1px solid #e2e8f0; }
.profile-avatar { width:65px; height:65px; margin:0 auto 12px; font-size:25px; }
.profile-top h2 { margin:0 0 10px; font-size:19px; }
.detail-list { display:grid; gap:18px; padding:22px 0; }
.detail-item { display:flex; align-items:center; gap:13px; color:#2563eb; }
.detail-item div { display:flex; flex-direction:column; gap:4px; min-width:0; }
.detail-item span { font-size:12px; color:#64748b; }
.detail-item strong { font-size:13px; color:#1e293b; overflow-wrap:anywhere; }
@media(max-width:650px) {
  .suppliers-page { padding:16px; }
  .page-header { align-items:flex-start; flex-direction:column; }
  .toolbar { flex-direction:column; }
  .search-box { width:auto; }
  .refresh-btn { align-self:flex-start; }
}
</style>
