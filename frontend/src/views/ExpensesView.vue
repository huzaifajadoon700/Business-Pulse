<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  Plus,
  Search,
  RefreshCw,
  Pencil,
  Power,
  X,
  Wallet,
  Receipt,
  AlertCircle,
  CalendarDays,
} from 'lucide-vue-next'

import expenseService from '../services/expenseService'
import expenseCategoryService from '../services/expenseCategoryService'

const expenses = ref([])
const categories = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const search = ref('')
const categoryFilter = ref('ALL')
const statusFilter = ref('ALL')

const showModal = ref(false)
const editingId = ref(null)

const today = new Date()
const localToday = [
  today.getFullYear(),
  String(today.getMonth() + 1).padStart(2, '0'),
  String(today.getDate()).padStart(2, '0'),
].join('-')

const emptyForm = () => ({
  categoryId: '',
  amount: '',
  expenseDate: localToday,
  paymentMethod: 'Cash',
  referenceNumber: '',
  description: '',
})

const form = ref(emptyForm())

const filteredExpenses = computed(() => {
  const keyword = search.value.trim().toLowerCase()

  return expenses.value.filter((expense) => {
    const categoryName = expense.category?.name || ''
    const matchesSearch =
      !keyword ||
      [categoryName, expense.paymentMethod, expense.referenceNumber, expense.description].some(
        (value) => value?.toLowerCase().includes(keyword),
      )

    const matchesCategory =
      categoryFilter.value === 'ALL' || String(expense.category?.id) === categoryFilter.value

    const matchesStatus =
      statusFilter.value === 'ALL' ||
      (statusFilter.value === 'ACTIVE' && expense.active) ||
      (statusFilter.value === 'INACTIVE' && !expense.active)

    return matchesSearch && matchesCategory && matchesStatus
  })
})

const totalExpenses = computed(() =>
  expenses.value
    .filter((expense) => expense.active)
    .reduce((sum, expense) => sum + Number(expense.amount || 0), 0),
)

const activeCount = computed(() => expenses.value.filter((expense) => expense.active).length)

const inactiveCount = computed(() => expenses.value.filter((expense) => !expense.active).length)

function formatCurrency(amount) {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 2,
  }).format(Number(amount) || 0)
}

function formatDate(date) {
  if (!date) return '—'

  return new Date(`${date}T00:00:00`).toLocaleDateString('en-PK', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  })
}

async function fetchData() {
  loading.value = true
  error.value = ''

  try {
    const [expenseResponse, categoryResponse] = await Promise.all([
      expenseService.getAll(),
      expenseCategoryService.getActive(),
    ])

    expenses.value = expenseResponse.data || []
    categories.value = categoryResponse.data || []
  } catch (err) {
    console.error(err)
    error.value = err.response?.data?.message || 'Unable to load expense information.'
  } finally {
    loading.value = false
  }
}

function openAddModal() {
  editingId.value = null
  form.value = emptyForm()
  error.value = ''
  showModal.value = true
}

function openEditModal(expense) {
  editingId.value = expense.id

  form.value = {
    categoryId: expense.category?.id || '',
    amount: expense.amount ?? '',
    expenseDate: expense.expenseDate || localToday,
    paymentMethod: expense.paymentMethod || 'Cash',
    referenceNumber: expense.referenceNumber || '',
    description: expense.description || '',
  }

  error.value = ''
  showModal.value = true
}

function closeModal() {
  showModal.value = false
  editingId.value = null
  form.value = emptyForm()
}

async function saveExpense() {
  if (!form.value.categoryId) {
    error.value = 'Please select an expense category.'
    return
  }

  if (!form.value.amount || Number(form.value.amount) <= 0) {
    error.value = 'Amount must be greater than zero.'
    return
  }

  if (!form.value.expenseDate || !form.value.paymentMethod.trim()) {
    error.value = 'Expense date and payment method are required.'
    return
  }

  saving.value = true
  error.value = ''

  const payload = {
    categoryId: Number(form.value.categoryId),
    amount: Number(form.value.amount),
    expenseDate: form.value.expenseDate,
    paymentMethod: form.value.paymentMethod.trim(),
    referenceNumber: form.value.referenceNumber.trim(),
    description: form.value.description.trim(),
  }

  try {
    if (editingId.value) {
      await expenseService.update(editingId.value, payload)
    } else {
      await expenseService.create(payload)
    }

    closeModal()
    await fetchData()
  } catch (err) {
    console.error(err)
    error.value = err.response?.data?.message || 'Unable to save expense.'
  } finally {
    saving.value = false
  }
}

async function toggleExpense(expense) {
  const confirmed = window.confirm(`${expense.active ? 'Deactivate' : 'Activate'} this expense?`)

  if (!confirmed) return

  error.value = ''

  try {
    if (expense.active) {
      await expenseService.deactivate(expense.id)
    } else {
      await expenseService.activate(expense.id)
    }

    await fetchData()
  } catch (err) {
    console.error(err)
    error.value = err.response?.data?.message || 'Unable to update expense status.'
  }
}

onMounted(fetchData)

const paging = useTable(filteredExpenses, {
  name: 'description',
  category: 'category.name',
  date: 'expenseDate',
  method: 'paymentMethod',
  amount: (row) => Number(row.amount),
  status: (row) => (row.active ? 'Active' : 'Inactive'),
})
</script>

<template>
  <div class="expenses-page">
    <div class="page-header">
      <div>
        <h1>Expenses</h1>
        <p>Track and manage your business expenses.</p>
      </div>

      <button class="primary-btn" @click="openAddModal">
        <Plus :size="17" />
        Add Expense
      </button>
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon total"><Wallet :size="21" /></div>
        <div>
          <span>Total Active Expenses</span>
          <strong>{{ formatCurrency(totalExpenses) }}</strong>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon active"><Receipt :size="21" /></div>
        <div>
          <span>Active Records</span>
          <strong>{{ activeCount }}</strong>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon inactive"><CalendarDays :size="21" /></div>
        <div>
          <span>Inactive Records</span>
          <strong>{{ inactiveCount }}</strong>
        </div>
      </div>
    </div>

    <div v-if="error && !showModal" class="error-message">
      <AlertCircle :size="17" />
      {{ error }}
    </div>

    <div class="content-card">
      <div class="table-toolbar">
        <div>
          <h2>All Expenses</h2>
          <p>View and manage recorded expenses.</p>
        </div>

        <div class="toolbar-actions">
          <div class="search-box">
            <Search :size="17" />
            <input v-model="search" placeholder="Search expenses..." />
          </div>

          <select v-model="categoryFilter" class="filter-select">
            <option value="ALL">All Categories</option>
            <option v-for="category in categories" :key="category.id" :value="String(category.id)">
              {{ category.name }}
            </option>
          </select>

          <select v-model="statusFilter" class="filter-select">
            <option value="ALL">All Status</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>

          <button class="icon-btn" title="Refresh" @click="fetchData">
            <RefreshCw :size="17" />
          </button>
        </div>
      </div>

      <div v-if="loading" class="loading-state">Loading expenses...</div>

      <div v-else-if="filteredExpenses.length === 0" class="empty-state">
        <Receipt :size="36" />
        <h3>No expenses found</h3>
        <p>Try changing your filters or add a new expense.</p>
      </div>

      <div v-else class="table-scroll">
        <table>
          <thead>
            <tr>
              <SortHeader :table="paging" column="name">EXPENSE</SortHeader>
              <SortHeader :table="paging" column="category">CATEGORY</SortHeader>
              <SortHeader :table="paging" column="date">DATE</SortHeader>
              <SortHeader :table="paging" column="method">PAYMENT METHOD</SortHeader>
              <SortHeader :table="paging" column="amount">AMOUNT</SortHeader>
              <SortHeader :table="paging" column="status">STATUS</SortHeader>
              <th>ACTIONS</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="expense in paging.rows" :key="expense.id">
              <td>
                <div class="expense-info">
                  <strong>
                    {{ expense.description || expense.referenceNumber || `Expense #${expense.id}` }}
                  </strong>
                  <span>{{ expense.referenceNumber || 'No reference' }}</span>
                </div>
              </td>

              <td>
                <span class="category-badge">
                  {{ expense.category?.name || 'Uncategorized' }}
                </span>
              </td>

              <td>{{ formatDate(expense.expenseDate) }}</td>

              <td>{{ expense.paymentMethod || '—' }}</td>

              <td class="amount-cell">
                {{ formatCurrency(expense.amount) }}
              </td>

              <td>
                <span
                  class="status-badge"
                  :class="expense.active ? 'status-active' : 'status-inactive'"
                >
                  {{ expense.active ? 'Active' : 'Inactive' }}
                </span>
              </td>

              <td>
                <div class="row-actions">
                  <button class="edit-btn" title="Edit expense" @click="openEditModal(expense)">
                    <Pencil :size="16" />
                  </button>

                  <button
                    :class="expense.active ? 'deactivate-btn' : 'activate-btn'"
                    :title="expense.active ? 'Deactivate' : 'Activate'"
                    @click="toggleExpense(expense)"
                  >
                    <Power :size="16" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <TablePager :table="paging" />
    </div>

    <div v-if="showModal" class="modal-overlay" @click.self="closeModal">
      <div class="modal">
        <div class="modal-header">
          <div>
            <h2>{{ editingId ? 'Edit Expense' : 'Record New Expense' }}</h2>
            <p>Enter the expense details below.</p>
          </div>

          <button class="close-btn" @click="closeModal">
            <X :size="20" />
          </button>
        </div>

        <form @submit.prevent="saveExpense">
          <div class="form-grid">
            <div class="form-group">
              <label>Expense Category *</label>
              <select v-model="form.categoryId" required>
                <option value="" disabled>Select category</option>
                <option
                  v-for="category in categories"
                  :key="category.id"
                  :value="String(category.id)"
                >
                  {{ category.name }}
                </option>
              </select>
              <small v-if="categories.length === 0"> Add an active expense category first. </small>
            </div>

            <div class="form-group">
              <label>Amount (PKR) *</label>
              <input
                v-model="form.amount"
                type="number"
                min="0.01"
                step="0.01"
                placeholder="e.g. 25000"
                required
              />
            </div>

            <div class="form-group">
              <label>Expense Date *</label>
              <input v-model="form.expenseDate" type="date" required />
            </div>

            <div class="form-group">
              <label>Payment Method *</label>
              <select v-model="form.paymentMethod" required>
                <option value="Cash">Cash</option>
                <option value="Bank Transfer">Bank Transfer</option>
                <option value="Credit Card">Credit Card</option>
                <option value="Debit Card">Debit Card</option>
                <option value="Cheque">Cheque</option>
                <option value="Online Payment">Online Payment</option>
                <option value="Other">Other</option>
              </select>
            </div>

            <div class="form-group full-width">
              <label>Reference Number</label>
              <input
                v-model="form.referenceNumber"
                type="text"
                maxlength="150"
                placeholder="Invoice or transaction reference"
              />
            </div>

            <div class="form-group full-width">
              <label>Description</label>
              <textarea
                v-model="form.description"
                rows="3"
                maxlength="1000"
                placeholder="Add expense details..."
              />
            </div>
          </div>

          <div v-if="error" class="error-message">
            <AlertCircle :size="16" />
            {{ error }}
          </div>

          <div class="modal-actions">
            <button type="button" class="cancel-btn" @click="closeModal">Cancel</button>

            <button type="submit" class="primary-btn" :disabled="saving || categories.length === 0">
              {{ saving ? 'Saving...' : editingId ? 'Save Changes' : 'Record Expense' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.expenses-page {
  color: #0f172a;
}
.page-header,
.table-toolbar,
.toolbar-actions,
.row-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.page-header {
  margin-bottom: 25px;
}
.page-header h1 {
  margin: 0;
  font-size: 25px;
  font-weight: 750;
}
.page-header p,
.table-toolbar p {
  color: #64748b;
  margin: 7px 0 0;
  font-size: 13px;
}
.primary-btn,
.cancel-btn,
.icon-btn,
.edit-btn,
.activate-btn,
.deactivate-btn,
.close-btn {
  border: 0;
  border-radius: 9px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-weight: 600;
}
.primary-btn {
  background: #2563eb;
  color: white;
  padding: 11px 16px;
}
.primary-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 22px;
}
.stat-card {
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 13px;
  padding: 19px;
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}
.stat-card span {
  display: block;
  color: #64748b;
  font-size: 12px;
  margin-bottom: 5px;
}
.stat-card strong {
  font-size: 20px;
  overflow-wrap: anywhere;
}
.stat-icon {
  width: 43px;
  height: 43px;
  flex-shrink: 0;
  border-radius: 11px;
  display: grid;
  place-items: center;
}
.stat-icon.total {
  color: #2563eb;
  background: #eff6ff;
}
.stat-icon.active {
  color: #059669;
  background: #ecfdf5;
}
.stat-icon.inactive {
  color: #d97706;
  background: #fffbeb;
}
.content-card {
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 13px;
  overflow: hidden;
}
.table-toolbar {
  padding: 20px;
}
.table-toolbar h2 {
  margin: 0;
  font-size: 16px;
}
.toolbar-actions {
  flex-wrap: wrap;
  justify-content: flex-end;
}
.search-box {
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid #e2e8f0;
  border-radius: 9px;
  padding: 9px 11px;
  color: #64748b;
}
.search-box input {
  border: 0;
  outline: 0;
  width: 150px;
  color: #0f172a;
}
.filter-select {
  border: 1px solid #e2e8f0;
  background: white;
  border-radius: 9px;
  padding: 9px;
  color: #334155;
  outline: 0;
}
.icon-btn {
  width: 38px;
  height: 38px;
  background: #f1f5f9;
  color: #475569;
}
.table-scroll {
  overflow-x: auto;
}
table {
  width: 100%;
  border-collapse: collapse;
  white-space: nowrap;
}
th {
  background: #f8fafc;
  color: #64748b;
  font-size: 10px;
  letter-spacing: 0.06em;
  text-align: left;
  padding: 13px 16px;
}
td {
  border-top: 1px solid #eef2f7;
  padding: 14px 16px;
  font-size: 12px;
}
.expense-info {
  display: flex;
  flex-direction: column;
  gap: 5px;
  max-width: 230px;
  white-space: normal;
}
.expense-info strong {
  font-size: 12px;
}
.expense-info span {
  color: #94a3b8;
  font-size: 11px;
}
.category-badge {
  color: #1d4ed8;
  background: #eff6ff;
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 600;
}
.amount-cell {
  font-weight: 700;
  color: #0f172a;
}
.status-badge {
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 650;
}
.status-active {
  color: #047857;
  background: #ecfdf5;
}
.status-inactive {
  color: #b45309;
  background: #fffbeb;
}
.row-actions {
  justify-content: flex-start;
}
.edit-btn,
.activate-btn,
.deactivate-btn {
  width: 32px;
  height: 32px;
  background: #f1f5f9;
  color: #475569;
}
.activate-btn {
  color: #059669;
  background: #ecfdf5;
}
.deactivate-btn {
  color: #dc2626;
  background: #fef2f2;
}
.loading-state,
.empty-state {
  padding: 48px 20px;
  text-align: center;
  color: #64748b;
}
.empty-state h3 {
  color: #0f172a;
  margin-bottom: 5px;
}
.empty-state p {
  font-size: 13px;
}
.error-message {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #b91c1c;
  background: #fef2f2;
  border-radius: 8px;
  padding: 10px 12px;
  margin: 12px 20px;
  font-size: 13px;
}
.modal-overlay {
  position: fixed;
  inset: 0;
  background: #0f172a80;
  display: grid;
  place-items: center;
  padding: 18px;
  z-index: 1000;
  overflow-y: auto;
}
.modal {
  width: 100%;
  max-width: 560px;
  background: white;
  border-radius: 15px;
  padding: 23px;
  box-shadow: 0 20px 60px #0f172a30;
  margin: auto;
}
.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 22px;
}
.modal-header h2 {
  margin: 0;
  font-size: 19px;
}
.modal-header p {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 12px;
}
.close-btn {
  width: 34px;
  height: 34px;
  background: #f1f5f9;
  color: #475569;
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 15px;
}
.form-group {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 16px;
  min-width: 0;
}
.form-group label {
  font-size: 12px;
  font-weight: 650;
  color: #334155;
}
.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #dbe3ed;
  border-radius: 8px;
  padding: 11px 12px;
  outline: none;
  font: inherit;
  font-size: 13px;
  background: white;
  color: #0f172a;
}
.form-group input:focus,
.form-group select:focus,
.form-group textarea:focus {
  border-color: #2563eb;
}
.form-group textarea {
  resize: vertical;
}
.form-group small {
  color: #b45309;
  font-size: 11px;
}
.full-width {
  grid-column: 1 / -1;
}
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}
.cancel-btn {
  padding: 10px 15px;
  color: #475569;
  background: #f1f5f9;
}
.modal .error-message {
  margin: 0;
}
@media (max-width: 900px) {
  .table-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }
  .toolbar-actions {
    justify-content: flex-start;
    width: 100%;
  }
}
@media (max-width: 700px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }
  .toolbar-actions {
    flex-direction: column;
    align-items: stretch;
  }
  .search-box input {
    width: 100%;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
