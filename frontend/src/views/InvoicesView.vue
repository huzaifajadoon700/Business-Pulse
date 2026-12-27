
<script setup>
import { toDateInput } from '../utils/date'
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted, watch } from 'vue'
import {
  FileText,
  Plus,
  Search,
  Download,
  Eye,
  CreditCard,
  RefreshCw,
  X,
  Receipt,
  Wallet,
  CircleDollarSign,
  Clock,
  CheckCircle2,
  AlertCircle,
  CalendarDays,
  UserRound,
  ShoppingCart,
} from 'lucide-vue-next'

import invoiceService from '../services/invoiceService'
import { useAuth } from '../stores/auth'

const { isAdmin } = useAuth()

const invoices = ref([])
const completedOrders = ref([])

const loading = ref(false)
const saving = ref(false)
const downloadingId = ref(null)

const error = ref('')
const success = ref('')

const searchQuery = ref('')
const statusFilter = ref('ALL')

const showCreateModal = ref(false)
const showPaymentModal = ref(false)
const showDetailsModal = ref(false)

const selectedInvoice = ref(null)

const today = toDateInput()

function getDateAfterDays(days) {
  const date = new Date()
  date.setDate(date.getDate() + days)
  return toDateInput(date)
}

const invoiceForm = ref({
  salesOrderId: '',
  invoiceDate: today,
  dueDate: getDateAfterDays(14),
  discount: 0,
  taxRate: '',
  tax: 0,
  notes: '',
})

const paymentForm = ref({
  amount: '',
  paymentDate: today,
  paymentMethod: 'Cash',
  referenceNumber: '',
  notes: '',
})

const paymentMethods = [
  'Cash',
  'Bank Transfer',
  'Credit Card',
  'Debit Card',
  'Cheque',
  'Online Payment',
]

const filteredInvoices = computed(() => {
  let result = [...invoices.value]

  if (statusFilter.value !== 'ALL') {
    result = result.filter(
      (invoice) => invoice.paymentStatus === statusFilter.value,
    )
  }

  const query = searchQuery.value.trim().toLowerCase()

  if (query) {
    result = result.filter((invoice) => {
      const invoiceNumber = invoice.invoiceNumber || ''
      const customerName =
        invoice.customer?.name ||
        invoice.customer?.fullName ||
        ''

      return (
        invoiceNumber.toLowerCase().includes(query) ||
        String(invoice.id).includes(query) ||
        customerName.toLowerCase().includes(query)
      )
    })
  }

  return result
})

const stats = computed(() => {
  const all = invoices.value

  return {
    total: all.length,

    invoiced: all
      .filter((invoice) => invoice.paymentStatus !== 'CANCELLED')
      .reduce((sum, invoice) => sum + Number(invoice.grandTotal || 0), 0),

    collected: all.reduce(
      (sum, invoice) => sum + Number(invoice.paidAmount || 0),
      0,
    ),

    outstanding: all.reduce(
      (sum, invoice) => sum + Number(invoice.balance || 0),
      0,
    ),
  }
})

const selectedOrder = computed(() => {
  return completedOrders.value.find(
    (order) => String(order.id) === String(invoiceForm.value.salesOrderId),
  )
})

// Fill in the tax amount from the percentage, after the discount
watch(
  () => [invoiceForm.value.taxRate, invoiceForm.value.discount, selectedOrder.value?.totalAmount],
  () => {
    const { taxRate, discount } = invoiceForm.value
    if (taxRate === '') return

    const taxable = Number(selectedOrder.value?.totalAmount || 0) - Number(discount || 0)
    invoiceForm.value.tax = Math.max(0, Math.round(taxable * Number(taxRate)) / 100)
  },
)

const invoicePreviewTotal = computed(() => {
  const subtotal = Number(selectedOrder.value?.totalAmount || 0)
  const discount = Number(invoiceForm.value.discount || 0)
  const tax = Number(invoiceForm.value.tax || 0)

  return Math.max(0, subtotal - discount + tax)
})

const customerName = (invoice) => {
  return (
    invoice?.customer?.name ||
    invoice?.customer?.fullName ||
    'Unknown Customer'
  )
}

const formatCurrency = (value) => {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 2,
  }).format(Number(value || 0))
}

const formatDate = (value) => {
  if (!value) return '-'

  return new Date(`${value}T00:00:00`).toLocaleDateString('en-PK', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  })
}

const canPay = (invoice) =>
  invoice.paymentStatus !== 'CANCELLED' && Number(invoice.balance) > 0

const statusClass = (status) => {
  switch (status) {
    case 'CANCELLED':
      return 'cancelled'

    case 'PAID':
      return 'paid'

    case 'PARTIALLY_PAID':
      return 'partial'

    case 'UNPAID':
      return 'unpaid'

    default:
      return 'unpaid'
  }
}

const statusLabel = (status) => {
  switch (status) {
    case 'CANCELLED':
      return 'Cancelled'

    case 'PAID':
      return 'Paid'

    case 'PARTIALLY_PAID':
      return 'Partially Paid'

    case 'UNPAID':
      return 'Unpaid'

    default:
      return status || 'Unknown'
  }
}

const getErrorMessage = (err, fallback) => {
  return (
    err.response?.data?.message ||
    err.response?.data?.error ||
    err.message ||
    fallback
  )
}

async function fetchInvoices() {
  loading.value = true
  error.value = ''

  try {
    const response = await invoiceService.getAll()
    invoices.value = response.data || []
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Unable to load invoices.',
    )
  } finally {
    loading.value = false
  }
}


async function fetchCompletedOrders() {
  try {
    const [ordersResponse, invoicedIdsResponse] = await Promise.all([
      invoiceService.getSalesOrders(),
      invoiceService.getInvoicedSalesOrderIds(),
    ])

    // Convert IDs to strings to ensure reliable comparison
    const invoicedOrderIds = new Set(
      (invoicedIdsResponse.data || []).map((id) => String(id)),
    )

    completedOrders.value = (ordersResponse.data || []).filter((order) => {
      const isCompleted =
        String(order.status || '').toUpperCase() === 'COMPLETED'

      const alreadyInvoiced = invoicedOrderIds.has(String(order.id))

      return isCompleted && !alreadyInvoiced
    })
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Unable to load eligible completed sales orders.',
    )
  }
}


async function openCreateModal() {
  error.value = ''
  success.value = ''

  await fetchInvoices()
  await fetchCompletedOrders()

  invoiceForm.value = {
    salesOrderId: '',
    invoiceDate: today,
    dueDate: getDateAfterDays(14),
    discount: 0,
    taxRate: '',
    tax: 0,
    notes: '',
  }

  showCreateModal.value = true
}

async function createInvoice() {
  error.value = ''
  success.value = ''

  if (!invoiceForm.value.salesOrderId) {
    error.value = 'Please select a completed sales order.'
    return
  }

  if (!invoiceForm.value.invoiceDate || !invoiceForm.value.dueDate) {
    error.value = 'Please select invoice and due dates.'
    return
  }

  if (invoiceForm.value.dueDate < invoiceForm.value.invoiceDate) {
    error.value = 'Due date cannot be before invoice date.'
    return
  }

  if (Number(invoiceForm.value.discount) < 0 || Number(invoiceForm.value.tax) < 0) {
    error.value = 'Discount and tax cannot be negative.'
    return
  }

  if (invoicePreviewTotal.value <= 0) {
    error.value = 'Invoice total must be greater than zero.'
    return
  }

  saving.value = true

  try {
    await invoiceService.create({
      salesOrderId: Number(invoiceForm.value.salesOrderId),
      invoiceDate: invoiceForm.value.invoiceDate,
      dueDate: invoiceForm.value.dueDate,
      discount: Number(invoiceForm.value.discount || 0),
      tax: Number(invoiceForm.value.tax || 0),
      notes: invoiceForm.value.notes,
    })

    showCreateModal.value = false
    success.value = 'Invoice created successfully.'

    await fetchInvoices()
    await fetchCompletedOrders()
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Failed to create invoice.',
    )
  } finally {
    saving.value = false
  }
}

function openPaymentModal(invoice) {
  selectedInvoice.value = invoice

  paymentForm.value = {
    amount: '',
    paymentDate: today,
    paymentMethod: 'Cash',
    referenceNumber: '',
    notes: '',
  }

  error.value = ''
  success.value = ''
  showPaymentModal.value = true
}

async function recordPayment() {
  if (!selectedInvoice.value) return

  error.value = ''
  success.value = ''

  const amount = Number(paymentForm.value.amount)
  const balance = Number(selectedInvoice.value.balance || 0)

  if (!amount || amount <= 0) {
    error.value = 'Enter a valid payment amount.'
    return
  }

  if (amount > balance) {
    error.value = 'Payment cannot exceed the remaining balance.'
    return
  }

  if (!paymentForm.value.paymentDate || !paymentForm.value.paymentMethod) {
    error.value = 'Payment date and method are required.'
    return
  }

  saving.value = true

  try {
    await invoiceService.addPayment(selectedInvoice.value.id, {
      amount,
      paymentDate: paymentForm.value.paymentDate,
      paymentMethod: paymentForm.value.paymentMethod,
      referenceNumber: paymentForm.value.referenceNumber,
      notes: paymentForm.value.notes,
    })

    showPaymentModal.value = false
    success.value = 'Payment recorded successfully.'

    await fetchInvoices()

    if (showDetailsModal.value && selectedInvoice.value) {
      const response = await invoiceService.getById(
        selectedInvoice.value.id,
      )
      selectedInvoice.value = response.data
    }
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Failed to record payment.',
    )
  } finally {
    saving.value = false
  }
}

async function openDetails(invoice) {
  error.value = ''

  try {
    const response = await invoiceService.getById(invoice.id)
    selectedInvoice.value = response.data
    showDetailsModal.value = true
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Unable to load invoice details.',
    )
  }
}

async function downloadPdf(invoice) {
  downloadingId.value = invoice.id
  error.value = ''

  try {
    const response = await invoiceService.downloadPdf(invoice.id)

    const blob = new Blob([response.data], {
      type: 'application/pdf',
    })

    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')

    link.href = url
    link.download = `${invoice.invoiceNumber || `invoice-${invoice.id}`}.pdf`

    document.body.appendChild(link)
    link.click()
    link.remove()

    window.URL.revokeObjectURL(url)
  } catch (err) {
    error.value = getErrorMessage(
      err,
      'Failed to download invoice PDF.',
    )
  } finally {
    downloadingId.value = null
  }
}

function closeModals() {
  showCreateModal.value = false
  showPaymentModal.value = false
  showDetailsModal.value = false
  selectedInvoice.value = null
}

onMounted(fetchInvoices)

const paging = useTable(filteredInvoices, {
  number: 'invoiceNumber',
  customer: (row) => customerName(row),
  date: 'invoiceDate',
  due: 'dueDate',
  total: (row) => Number(row.grandTotal),
  paid: (row) => Number(row.paidAmount),
  balance: (row) => Number(row.balance),
  status: 'paymentStatus',
})
</script>

<template>
  <div class="invoices-page">
    <!-- Page Header -->
    <div class="page-header">
      <div>
        <div class="breadcrumb">Finance / Invoices</div>
        <h1>Invoice Management</h1>
        <p>Manage customer invoices, payments and outstanding balances.</p>
      </div>

      <button class="primary-btn" @click="openCreateModal">
        <Plus :size="18" />
        Create Invoice
      </button>
    </div>

    <!-- Alerts -->
    <div v-if="error" class="alert alert-error">
      <AlertCircle :size="18" />
      <span>{{ error }}</span>
      <button @click="error = ''"><X :size="16" /></button>
    </div>

    <div v-if="success" class="alert alert-success">
      <CheckCircle2 :size="18" />
      <span>{{ success }}</span>
      <button @click="success = ''"><X :size="16" /></button>
    </div>

    <!-- Statistics -->
    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon blue">
          <Receipt :size="21" />
        </div>
        <div class="stat-content">
          <span>Total Invoices</span>
          <strong>{{ stats.total }}</strong>
          <small>All generated invoices</small>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon purple">
          <FileText :size="21" />
        </div>
        <div class="stat-content">
          <span>Total Invoiced</span>
          <strong>{{ formatCurrency(stats.invoiced) }}</strong>
          <small>Total invoice value</small>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon green">
          <Wallet :size="21" />
        </div>
        <div class="stat-content">
          <span>Collected</span>
          <strong>{{ formatCurrency(stats.collected) }}</strong>
          <small>Payments received</small>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon orange">
          <Clock :size="21" />
        </div>
        <div class="stat-content">
          <span>Outstanding</span>
          <strong>{{ formatCurrency(stats.outstanding) }}</strong>
          <small>Remaining customer balance</small>
        </div>
      </div>
    </div>

    <!-- Invoice List -->
    <section class="content-card">
      <div class="section-header">
        <div>
          <h2>All Invoices</h2>
          <p>View and manage your generated invoices.</p>
        </div>

        <button
          class="icon-btn"
          title="Refresh invoices"
          @click="fetchInvoices"
        >
          <RefreshCw :size="17" />
        </button>
      </div>

      <!-- Search and Filters -->
      <div class="toolbar">
        <div class="search-box">
          <Search :size="18" />
          <input
            v-model="searchQuery"
            type="text"
            placeholder="Search invoice or customer..."
          />
        </div>

        <select v-model="statusFilter" class="filter-select">
          <option value="ALL">All Statuses</option>
          <option value="UNPAID">Unpaid</option>
          <option value="PARTIALLY_PAID">Partially Paid</option>
          <option value="PAID">Paid</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
      </div>

      <div v-if="loading" class="loading-state">
        <RefreshCw :size="22" class="spin" />
        <span>Loading invoices...</span>
      </div>

      <div v-else-if="filteredInvoices.length === 0" class="empty-state">
        <div class="empty-icon">
          <FileText :size="30" />
        </div>
        <h3>No invoices found</h3>
        <p>
          {{
            searchQuery || statusFilter !== 'ALL'
              ? 'Try changing your search or filters.'
              : 'Create your first invoice from a completed sales order.'
          }}
        </p>

        <button
          v-if="!searchQuery && statusFilter === 'ALL'"
          class="primary-btn"
          @click="openCreateModal"
        >
          <Plus :size="17" />
          Create Invoice
        </button>
      </div>

      <div v-else class="table-wrapper">
        <table class="invoice-table">
          <thead>
            <tr>
              <SortHeader :table="paging" column="number">Invoice</SortHeader>
              <SortHeader :table="paging" column="customer">Customer</SortHeader>
              <SortHeader :table="paging" column="date">Invoice Date</SortHeader>
              <SortHeader :table="paging" column="due">Due Date</SortHeader>
              <SortHeader :table="paging" column="total">Total Amount</SortHeader>
              <SortHeader :table="paging" column="paid">Paid</SortHeader>
              <SortHeader :table="paging" column="balance">Balance</SortHeader>
              <SortHeader :table="paging" column="status">Status</SortHeader>
              <th class="actions-heading">Actions</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="invoice in paging.rows" :key="invoice.id">
              <td>
                <div class="invoice-number">
                  <FileText :size="17" />
                  <div>
                    <strong>{{ invoice.invoiceNumber }}</strong>
                    <small>#{{ invoice.id }}</small>
                  </div>
                </div>
              </td>

              <td>
                <div class="customer-cell">
                  <UserRound :size="16" />
                  {{ customerName(invoice) }}
                </div>
              </td>

              <td>{{ formatDate(invoice.invoiceDate) }}</td>
              <td>{{ formatDate(invoice.dueDate) }}</td>

              <td class="amount-cell">
                {{ formatCurrency(invoice.grandTotal) }}
              </td>

              <td class="paid-amount">
                {{ formatCurrency(invoice.paidAmount) }}
              </td>

              <td class="balance-amount">
                {{ formatCurrency(invoice.balance) }}
              </td>

              <td>
                <span class="status-badge" :class="statusClass(invoice.paymentStatus)">
                  <span class="status-dot"></span>
                  {{ statusLabel(invoice.paymentStatus) }}
                </span>
              </td>

              <td>
                <div class="action-buttons">
                  <button
                    class="table-action"
                    title="View details"
                    @click="openDetails(invoice)"
                  >
                    <Eye :size="17" />
                  </button>

                  <button
                    v-if="isAdmin && canPay(invoice)"
                    class="table-action payment-action"
                    title="Record payment"
                    @click="openPaymentModal(invoice)"
                  >
                    <CreditCard :size="17" />
                  </button>

                  <button
                    class="table-action"
                    title="Download PDF"
                    :disabled="downloadingId === invoice.id"
                    @click="downloadPdf(invoice)"
                  >
                    <Download :size="17" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <TablePager :table="paging" />

      <div class="table-footer" v-if="!loading && filteredInvoices.length">
        {{ filteredInvoices.length }} of {{ invoices.length }} invoices match
      </div>
    </section>

    <!-- Create Invoice Modal -->
    <div
      v-if="showCreateModal"
      class="modal-overlay"
      @click.self="closeModals"
    >
      <section class="modal-card">
        <div class="modal-header">
          <div>
            <h2>Create Invoice</h2>
            <p>Generate an invoice from a completed sales order.</p>
          </div>

          <button class="close-btn" @click="closeModals">
            <X :size="20" />
          </button>
        </div>

        <form @submit.prevent="createInvoice">
          <div class="form-group">
            <label>Completed Sales Order *</label>

            <select
              v-model="invoiceForm.salesOrderId"
              required
            >
              <option value="" disabled>Select sales order</option>

              <option
                v-for="order in completedOrders"
                :key="order.id"
                :value="String(order.id)"
              >
                Order #{{ order.id }} -
                {{ order.customer?.name || order.customer?.fullName || 'Customer' }}
                ({{ formatCurrency(order.totalAmount) }})
              </option>
            </select>

            <small v-if="completedOrders.length === 0" class="field-hint">
              No eligible completed orders available.
            </small>
          </div>

          <div v-if="selectedOrder" class="selected-order">
            <div class="selected-order-icon">
              <ShoppingCart :size="20" />
            </div>

            <div>
              <strong>Order #{{ selectedOrder.id }}</strong>
              <span>
                {{ selectedOrder.items?.length || 0 }} items ·
                {{ formatCurrency(selectedOrder.totalAmount) }}
              </span>
            </div>
          </div>

          <div class="form-grid">
            <div class="form-group">
              <label>Invoice Date *</label>
              <input
                v-model="invoiceForm.invoiceDate"
                type="date"
                required
              />
            </div>

            <div class="form-group">
              <label>Due Date *</label>
              <input
                v-model="invoiceForm.dueDate"
                type="date"
                :min="invoiceForm.invoiceDate"
                required
              />
            </div>

            <div class="form-group">
              <label>Discount (PKR)</label>
              <input
                v-model.number="invoiceForm.discount"
                type="number"
                min="0"
                step="0.01"
                placeholder="0.00"
              />
            </div>

            <div class="form-group">
              <label for="tax-rate">Tax Rate (%)</label>
              <input
                id="tax-rate"
                v-model="invoiceForm.taxRate"
                type="number"
                min="0"
                max="100"
                step="0.01"
                placeholder="e.g. 18"
              />
            </div>

            <div class="form-group">
              <label for="tax-amount">Tax (PKR)</label>
              <input
                id="tax-amount"
                v-model.number="invoiceForm.tax"
                @input="invoiceForm.taxRate = ''"
                type="number"
                min="0"
                step="0.01"
                placeholder="0.00"
              />
            </div>
          </div>

          <div class="form-group">
            <label>Notes</label>
            <textarea
              v-model="invoiceForm.notes"
              rows="3"
              maxlength="1000"
              placeholder="Additional invoice notes..."
            ></textarea>
          </div>

          <div class="invoice-preview">
            <div>
              <span>Order Subtotal</span>
              <strong>
                {{ formatCurrency(selectedOrder?.totalAmount || 0) }}
              </strong>
            </div>

            <div>
              <span>Discount</span>
              <strong>
                - {{ formatCurrency(invoiceForm.discount) }}
              </strong>
            </div>

            <div>
              <span>Tax</span>
              <strong>{{ formatCurrency(invoiceForm.tax) }}</strong>
            </div>

            <div class="preview-total">
              <span>Grand Total</span>
              <strong>{{ formatCurrency(invoicePreviewTotal) }}</strong>
            </div>
          </div>

          <div v-if="error" class="modal-error">
            {{ error }}
          </div>

          <div class="modal-footer">
            <button
              type="button"
              class="secondary-btn"
              @click="closeModals"
            >
              Cancel
            </button>

            <button
              type="submit"
              class="primary-btn"
              :disabled="saving || !completedOrders.length"
            >
              <RefreshCw v-if="saving" :size="16" class="spin" />
              <Plus v-else :size="17" />
              {{ saving ? 'Creating...' : 'Create Invoice' }}
            </button>
          </div>
        </form>
      </section>
    </div>

    <!-- Payment Modal -->
    <div
      v-if="showPaymentModal && selectedInvoice"
      class="modal-overlay"
      @click.self="closeModals"
    >
      <section class="modal-card payment-modal">
        <div class="modal-header">
          <div>
            <h2>Record Payment</h2>
            <p>{{ selectedInvoice.invoiceNumber }}</p>
          </div>

          <button class="close-btn" @click="closeModals">
            <X :size="20" />
          </button>
        </div>

        <div class="payment-summary">
          <div>
            <span>Invoice Total</span>
            <strong>{{ formatCurrency(selectedInvoice.grandTotal) }}</strong>
          </div>

          <div>
            <span>Already Paid</span>
            <strong>{{ formatCurrency(selectedInvoice.paidAmount) }}</strong>
          </div>

          <div class="remaining">
            <span>Remaining Balance</span>
            <strong>{{ formatCurrency(selectedInvoice.balance) }}</strong>
          </div>
        </div>

        <form @submit.prevent="recordPayment">
          <div class="form-group">
            <label>Payment Amount (PKR) *</label>
            <input
              v-model.number="paymentForm.amount"
              type="number"
              min="0.01"
              :max="selectedInvoice.balance"
              step="0.01"
              required
              placeholder="Enter payment amount"
            />
          </div>

          <div class="form-grid">
            <div class="form-group">
              <label>Payment Date *</label>
              <input
                v-model="paymentForm.paymentDate"
                type="date"
                required
              />
            </div>

            <div class="form-group">
              <label>Payment Method *</label>
              <select v-model="paymentForm.paymentMethod" required>
                <option
                  v-for="method in paymentMethods"
                  :key="method"
                  :value="method"
                >
                  {{ method }}
                </option>
              </select>
            </div>
          </div>

          <div class="form-group">
            <label>Reference Number</label>
            <input
              v-model="paymentForm.referenceNumber"
              type="text"
              maxlength="100"
              placeholder="Transaction or cheque reference"
            />
          </div>

          <div class="form-group">
            <label>Notes</label>
            <textarea
              v-model="paymentForm.notes"
              rows="2"
              maxlength="1000"
              placeholder="Payment notes..."
            ></textarea>
          </div>

          <div v-if="error" class="modal-error">
            {{ error }}
          </div>

          <div class="modal-footer">
            <button
              type="button"
              class="secondary-btn"
              @click="closeModals"
            >
              Cancel
            </button>

            <button
              type="submit"
              class="primary-btn"
              :disabled="saving"
            >
              <RefreshCw v-if="saving" :size="16" class="spin" />
              <CreditCard v-else :size="17" />
              {{ saving ? 'Saving...' : 'Record Payment' }}
            </button>
          </div>
        </form>
      </section>
    </div>

    <!-- Invoice Details Modal -->
    <div
      v-if="showDetailsModal && selectedInvoice"
      class="modal-overlay"
      @click.self="closeModals"
    >
      <section class="modal-card details-modal">
        <div class="modal-header">
          <div>
            <h2>Invoice Details</h2>
            <p>{{ selectedInvoice.invoiceNumber }}</p>
          </div>

          <button class="close-btn" @click="closeModals">
            <X :size="20" />
          </button>
        </div>

        <div class="details-top">
          <div>
            <span>Customer</span>
            <strong>{{ customerName(selectedInvoice) }}</strong>
          </div>

          <div>
            <span>Payment Status</span>
            <strong>
              <span
                class="status-badge"
                :class="statusClass(selectedInvoice.paymentStatus)"
              >
                <span class="status-dot"></span>
                {{ statusLabel(selectedInvoice.paymentStatus) }}
              </span>
            </strong>
          </div>

          <div>
            <span>Invoice Date</span>
            <strong>{{ formatDate(selectedInvoice.invoiceDate) }}</strong>
          </div>

          <div>
            <span>Due Date</span>
            <strong>{{ formatDate(selectedInvoice.dueDate) }}</strong>
          </div>
        </div>

        <h3 class="detail-section-title">Invoice Items</h3>

        <div class="table-wrapper detail-items">
          <table class="invoice-table">
            <thead>
              <tr>
                <th>Product</th>
                <th>SKU</th>
                <th>Qty</th>
                <th>Unit Price</th>
                <th>Total</th>
              </tr>
            </thead>

            <tbody>
              <tr
                v-for="(item, index) in selectedInvoice.items || []"
                :key="item.id || index"
              >
                <td>{{ item.productName }}</td>
                <td>{{ item.sku || '-' }}</td>
                <td>{{ item.quantity }}</td>
                <td>{{ formatCurrency(item.unitPrice) }}</td>
                <td>{{ formatCurrency(item.lineTotal) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="details-totals">
          <div>
            <span>Subtotal</span>
            <strong>{{ formatCurrency(selectedInvoice.subtotal) }}</strong>
          </div>

          <div>
            <span>Discount</span>
            <strong>{{ formatCurrency(selectedInvoice.discount) }}</strong>
          </div>

          <div>
            <span>Tax</span>
            <strong>{{ formatCurrency(selectedInvoice.tax) }}</strong>
          </div>

          <div>
            <span>Grand Total</span>
            <strong>{{ formatCurrency(selectedInvoice.grandTotal) }}</strong>
          </div>

          <div>
            <span>Paid Amount</span>
            <strong class="green-text">
              {{ formatCurrency(selectedInvoice.paidAmount) }}
            </strong>
          </div>

          <div class="balance-row">
            <span>Balance Due</span>
            <strong>{{ formatCurrency(selectedInvoice.balance) }}</strong>
          </div>
        </div>

        <h3 class="detail-section-title">Payment History</h3>

        <div
          v-if="selectedInvoice.payments?.length"
          class="payment-history"
        >
          <div
            v-for="payment in selectedInvoice.payments"
            :key="payment.id"
            class="payment-history-item"
          >
            <div class="payment-history-icon">
              <CircleDollarSign :size="19" />
            </div>

            <div class="payment-history-info">
              <strong>{{ formatCurrency(payment.amount) }}</strong>
              <span>
                {{ payment.paymentMethod }} ·
                {{ formatDate(payment.paymentDate) }}
              </span>
              <small v-if="payment.referenceNumber">
                Ref: {{ payment.referenceNumber }}
              </small>
            </div>
          </div>
        </div>

        <div v-else class="no-payments">
          No payments recorded yet.
        </div>

        <div class="modal-footer details-actions">
          <button
            class="secondary-btn"
            @click="downloadPdf(selectedInvoice)"
            :disabled="downloadingId === selectedInvoice.id"
          >
            <Download :size="17" />
            Download PDF
          </button>

          <button
            v-if="isAdmin && canPay(selectedInvoice)"
            class="primary-btn"
            @click="openPaymentModal(selectedInvoice)"
          >
            <CreditCard :size="17" />
            Record Payment
          </button>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.invoices-page {
  padding: 28px;
  max-width: 1600px;
  margin: 0 auto;
  color: #172033;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 25px;
}

.breadcrumb {
  color: #7b879b;
  font-size: 12px;
  margin-bottom: 8px;
}

.page-header h1 {
  margin: 0;
  font-size: 26px;
  font-weight: 750;
  letter-spacing: -0.5px;
}

.page-header p {
  margin: 7px 0 0;
  color: #7b879b;
  font-size: 13px;
}

.primary-btn,
.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 40px;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 650;
  cursor: pointer;
  transition: 0.2s;
}

.primary-btn {
  border: 1px solid #2563eb;
  background: #2563eb;
  color: white;
}

.primary-btn:hover {
  background: #1d4ed8;
}

.primary-btn:disabled,
.secondary-btn:disabled,
.table-action:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.secondary-btn {
  background: white;
  color: #344054;
  border: 1px solid #dce2eb;
}

.secondary-btn:hover {
  background: #f8fafc;
}

.alert {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 15px;
  border-radius: 8px;
  margin-bottom: 16px;
  font-size: 13px;
}

.alert span {
  flex: 1;
}

.alert button {
  border: none;
  background: transparent;
  cursor: pointer;
  color: inherit;
}

.alert-error {
  color: #b42318;
  background: #fef3f2;
  border: 1px solid #fecdca;
}

.alert-success {
  color: #067647;
  background: #ecfdf3;
  border: 1px solid #abefc6;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 12px;
  padding: 19px;
  min-width: 0;
  box-shadow: 0 2px 8px rgba(16, 24, 40, 0.025);
}

.stat-icon {
  width: 45px;
  height: 45px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  flex-shrink: 0;
}

.stat-icon.blue {
  color: #2563eb;
  background: #eff6ff;
}

.stat-icon.purple {
  color: #7c3aed;
  background: #f5f3ff;
}

.stat-icon.green {
  color: #059669;
  background: #ecfdf3;
}

.stat-icon.orange {
  color: #d97706;
  background: #fffbeb;
}

.stat-content {
  min-width: 0;
}

.stat-content span,
.stat-content small {
  display: block;
  color: #7b879b;
  font-size: 12px;
}

.stat-content strong {
  display: block;
  margin: 5px 0;
  font-size: 19px;
  font-weight: 750;
  overflow-wrap: anywhere;
}

.content-card {
  background: white;
  border: 1px solid #e8edf4;
  border-radius: 12px;
  padding: 22px;
  box-shadow: 0 2px 8px rgba(16, 24, 40, 0.025);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.section-header h2 {
  font-size: 17px;
  margin: 0;
}

.section-header p {
  font-size: 12px;
  color: #7b879b;
  margin: 5px 0 0;
}

.icon-btn {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border: 1px solid #e3e8ef;
  border-radius: 8px;
  background: white;
  color: #64748b;
  cursor: pointer;
}

.icon-btn:hover {
  background: #f8fafc;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 9px;
  flex: 1;
  max-width: 380px;
  height: 40px;
  border: 1px solid #dce2eb;
  border-radius: 8px;
  padding: 0 12px;
  color: #94a3b8;
}

.search-box input {
  width: 100%;
  outline: none;
  border: none;
  font-size: 13px;
  color: #172033;
  background: transparent;
}

.filter-select {
  height: 40px;
  min-width: 170px;
  padding: 0 12px;
  border: 1px solid #dce2eb;
  border-radius: 8px;
  background: white;
  color: #344054;
  font-size: 13px;
  outline: none;
}

.table-wrapper {
  width: 100%;
  overflow-x: auto;
}

.invoice-table {
  width: 100%;
  border-collapse: collapse;
  white-space: nowrap;
}

.invoice-table th {
  background: #f8fafc;
  color: #64748b;
  text-align: left;
  padding: 13px 12px;
  font-size: 11px;
  font-weight: 700;
  border-bottom: 1px solid #e8edf4;
}

.invoice-table td {
  padding: 15px 12px;
  border-bottom: 1px solid #edf0f4;
  color: #475467;
  font-size: 12px;
}

.invoice-table tbody tr:hover {
  background: #fafcff;
}

.invoice-number {
  display: flex;
  align-items: center;
  gap: 9px;
  color: #2563eb;
}

.invoice-number div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.invoice-number strong {
  font-size: 12px;
  color: #172033;
}

.invoice-number small {
  color: #98a2b3;
  font-size: 10px;
}

.customer-cell {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #475467;
}

.amount-cell {
  font-weight: 700;
  color: #172033 !important;
}

.paid-amount {
  color: #059669 !important;
  font-weight: 600;
}

.balance-amount {
  color: #d97706 !important;
  font-weight: 600;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 10px;
  font-weight: 700;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.status-badge.paid {
  color: #067647;
  background: #ecfdf3;
}

.status-badge.partial {
  color: #b54708;
  background: #fffaeb;
}

.status-badge.cancelled {
  color: #475467;
  background: #f2f4f7;
}

.status-badge.unpaid {
  color: #b42318;
  background: #fef3f2;
}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 5px;
}

.table-action {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border: 1px solid #e8edf4;
  background: white;
  border-radius: 7px;
  color: #64748b;
  cursor: pointer;
}

.table-action:hover {
  color: #2563eb;
  border-color: #bfdbfe;
  background: #eff6ff;
}

.payment-action:hover {
  color: #059669;
  border-color: #a7f3d0;
  background: #ecfdf5;
}

.table-footer {
  border-top: 1px solid #edf0f4;
  margin-top: 12px;
  padding-top: 15px;
  color: #98a2b3;
  font-size: 11px;
}

.loading-state,
.empty-state {
  min-height: 220px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 10px;
  color: #94a3b8;
  text-align: center;
}

.empty-icon {
  width: 60px;
  height: 60px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  color: #2563eb;
  background: #eff6ff;
}

.empty-state h3 {
  margin: 5px 0 0;
  color: #344054;
  font-size: 16px;
}

.empty-state p {
  margin: 0 0 10px;
  font-size: 12px;
}

.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

/* Modals */
.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(15, 23, 42, 0.55);
  overflow-y: auto;
}

.modal-card {
  width: 100%;
  max-width: 570px;
  max-height: calc(100vh - 40px);
  overflow-y: auto;
  padding: 25px;
  border-radius: 14px;
  background: white;
  box-shadow: 0 20px 60px rgba(15, 23, 42, 0.2);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 15px;
  margin-bottom: 23px;
}

.modal-header h2 {
  margin: 0;
  color: #172033;
  font-size: 19px;
}

.modal-header p {
  margin: 6px 0 0;
  color: #7b879b;
  font-size: 12px;
}

.close-btn {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border: 1px solid #e8edf4;
  background: white;
  border-radius: 8px;
  color: #64748b;
  cursor: pointer;
}

.close-btn:hover {
  background: #f8fafc;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 16px;
}

.form-group label {
  color: #344054;
  font-size: 12px;
  font-weight: 650;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  min-height: 41px;
  border: 1px solid #dce2eb;
  border-radius: 8px;
  padding: 10px 12px;
  color: #172033;
  background: white;
  outline: none;
  font-family: inherit;
  font-size: 13px;
}

.form-group textarea {
  resize: vertical;
}

.form-group input:focus,
.form-group select:focus,
.form-group textarea:focus {
  border-color: #60a5fa;
  box-shadow: 0 0 0 3px #eff6ff;
}

.field-hint {
  color: #d97706;
  font-size: 11px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.selected-order {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px;
  border-radius: 9px;
  background: #eff6ff;
  margin-bottom: 18px;
}

.selected-order-icon {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  background: white;
  border-radius: 9px;
  color: #2563eb;
}

.selected-order div:last-child {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.selected-order strong {
  color: #1e40af;
  font-size: 12px;
}

.selected-order span {
  color: #64748b;
  font-size: 11px;
}

.invoice-preview {
  padding: 15px;
  border: 1px solid #e8edf4;
  border-radius: 9px;
  background: #f8fafc;
  margin-top: 5px;
}

.invoice-preview > div,
.payment-summary > div,
.details-totals > div {
  display: flex;
  justify-content: space-between;
  gap: 15px;
  padding: 7px 0;
  font-size: 12px;
}

.invoice-preview span,
.payment-summary span,
.details-totals span {
  color: #64748b;
}

.invoice-preview strong,
.payment-summary strong,
.details-totals strong {
  color: #344054;
}

.invoice-preview .preview-total {
  border-top: 1px solid #e2e8f0;
  margin-top: 7px;
  padding-top: 13px;
  font-size: 14px;
}

.preview-total strong {
  color: #2563eb;
  font-size: 16px;
}

.modal-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}

.modal-error {
  margin-top: 12px;
  padding: 10px 12px;
  color: #b42318;
  background: #fef3f2;
  border-radius: 7px;
  font-size: 12px;
}

.payment-modal {
  max-width: 500px;
}

.payment-summary {
  padding: 13px 15px;
  border-radius: 9px;
  background: #f8fafc;
  margin-bottom: 20px;
}

.payment-summary .remaining {
  border-top: 1px solid #e2e8f0;
  margin-top: 5px;
  padding-top: 12px;
}

.remaining strong {
  color: #d97706;
}

/* Details */
.details-modal {
  max-width: 850px;
}

.details-top {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
  padding: 17px;
  background: #f8fafc;
  border-radius: 10px;
}

.details-top > div {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.details-top span {
  color: #7b879b;
  font-size: 11px;
}

.details-top strong {
  color: #172033;
  font-size: 13px;
}

.detail-section-title {
  font-size: 14px;
  margin: 22px 0 12px;
  color: #172033;
}

.detail-items {
  border: 1px solid #edf0f4;
  border-radius: 8px;
}

.details-totals {
  width: 100%;
  max-width: 350px;
  margin: 16px 0 0 auto;
}

.details-totals > div {
  border-bottom: 1px solid #edf0f4;
}

.details-totals .balance-row {
  padding-top: 12px;
  border-top: 1px solid #dce2eb;
  border-bottom: none;
  font-weight: 700;
}

.balance-row strong {
  color: #d97706;
}

.green-text {
  color: #059669 !important;
}

.payment-history {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.payment-history-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid #edf0f4;
  border-radius: 9px;
}

.payment-history-icon {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  color: #059669;
  background: #ecfdf3;
  border-radius: 9px;
}

.payment-history-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.payment-history-info strong {
  font-size: 13px;
  color: #172033;
}

.payment-history-info span,
.payment-history-info small {
  color: #7b879b;
  font-size: 11px;
}

.no-payments {
  padding: 18px;
  border: 1px dashed #dce2eb;
  border-radius: 9px;
  color: #98a2b3;
  font-size: 12px;
  text-align: center;
}

.details-actions {
  justify-content: space-between;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .invoices-page {
    padding: 16px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .stats-grid {
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .stat-card {
    padding: 13px;
    gap: 9px;
  }

  .stat-icon {
    width: 36px;
    height: 36px;
  }

  .stat-content strong {
    font-size: 15px;
  }

  .toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .search-box {
    max-width: none;
  }

  .filter-select {
    width: 100%;
  }

  .content-card {
    padding: 14px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .modal-card {
    padding: 18px;
  }

  .details-top {
    grid-template-columns: 1fr 1fr;
  }

  .details-actions {
    flex-direction: column;
  }

  .details-actions button {
    width: 100%;
  }
}

@media (max-width: 400px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
