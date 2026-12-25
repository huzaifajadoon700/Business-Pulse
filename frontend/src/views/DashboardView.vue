<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  Users,
  Building2,
  DollarSign,
  ShoppingCart,
  RefreshCw,
  Wallet,
  Activity,
  Clock,
  CheckCircle,
  Package,
  AlertTriangle,
  ClipboardList,
  ArrowRight,
  Trophy,
} from 'lucide-vue-next'
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js'

import { Bar } from 'vue-chartjs'
import api from '../services/api'
import { useAuth } from '../stores/auth'

ChartJS.register(CategoryScale, LinearScale, BarElement, Title, Tooltip, Legend)
const monthlyPerformance = ref([])

const { isAdmin } = useAuth()

const loading = ref(false)
const error = ref('')

const dashboard = ref({
  totalEmployees: 0,
  totalDepartments: 0,
  departmentBreakdown: {},
  totalSalaryExpenditure: 0,
  totalOrders: 0,
  totalOrderValue: 0,
  totalRevenue: 0,
  pendingOrders: 0,
  completedOrders: 0,
  lowStockCount: 0,
  lowStockProducts: [],
  recentOrders: [],
})

const salaryByDepartment = ref([])
const topCustomers = ref([])
const bestSellingProducts = ref([])
const recentActivities = ref([])

const financeSummary = ref({
  totalRevenue: 0,
  totalExpenses: 0,
  totalPayroll: 0,
  netProfit: 0,
})

const expensesByCategory = ref([])
const monthlyExpenses = ref([])

const maxCategoryExpense = computed(() => {
  return Math.max(
    0,
    ...expensesByCategory.value.map((item) => Number(item.total) || 0),
  )
})

const maxMonthlyExpense = computed(() => {
  return Math.max(
    0,
    ...monthlyExpenses.value.map((item) => Number(item.total) || 0),
  )
})


const formatCurrency = (amount) => {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 0,
  }).format(Number(amount) || 0)
}

const formatDate = (date) => {
  if (!date) return 'N/A'

  return new Date(date).toLocaleDateString('en-PK', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  })
}

const maxDepartmentSalary = computed(() => {
  return Math.max(0, ...salaryByDepartment.value.map((item) => Number(item.totalSalary) || 0))
})

const maxDepartmentEmployees = computed(() => {
  return Math.max(0, ...Object.values(dashboard.value.departmentBreakdown || {}).map(Number))
})

async function fetchFinanceAnalytics() {
  try {
    const [summaryResponse, categoryResponse, monthlyResponse] = await Promise.all([
      api.get('/dashboard/finance-summary'),
      api.get('/dashboard/expenses-by-category'),
      api.get('/dashboard/monthly-expenses'),
    ])

    financeSummary.value = summaryResponse.data || {
      totalRevenue: 0,
      totalExpenses: 0,
      totalPayroll: 0,
      netProfit: 0,
    }

    expensesByCategory.value = categoryResponse.data || []
    monthlyExpenses.value = monthlyResponse.data || []
  } catch (err) {
    console.error('Unable to load finance analytics:', err)
  }
}

async function fetchDashboard() {
  loading.value = true
  error.value = ''
  fetchFinanceAnalytics()

  try {
    // Dashboard summary and salary analytics
    const [summaryResponse, salaryResponse] = await Promise.all([
      api.get('/dashboard/summary'),
      // Salary data is admin-only
      isAdmin.value ? api.get('/dashboard/salary-by-department') : { data: [] },
    ])

    dashboard.value = {
      ...dashboard.value,
      ...summaryResponse.data,
    }

    salaryByDepartment.value = salaryResponse.data || []

    // Monthly sales vs purchases performance
    try {
      const monthlyResponse = await api.get('/dashboard/monthly-performance')
      monthlyPerformance.value = monthlyResponse.data || []
    } catch (monthlyError) {
      console.error('Unable to load monthly performance:', monthlyError)
      monthlyPerformance.value = []
    }

    // Top customers
    try {
      const customersResponse = await api.get('/dashboard/top-customers')
      topCustomers.value = customersResponse.data || []
    } catch (customerError) {
      console.error('Unable to load top customers:', customerError)
      topCustomers.value = []
    }

    // Best-selling products
    try {
      const productsResponse = await api.get('/dashboard/best-selling-products')
      bestSellingProducts.value = productsResponse.data || []
    } catch (productError) {
      console.error('Unable to load best-selling products:', productError)
      bestSellingProducts.value = []
    }

    // Recent activities (Admin only)
    if (isAdmin.value) {
      try {
        const activityResponse = await api.get('/activity-logs')
        recentActivities.value = activityResponse.data.slice(0, 5)
      } catch (activityError) {
        console.error('Unable to load recent activities:', activityError)
        recentActivities.value = []
      }
    } else {
      recentActivities.value = []
    }
  } catch (err) {
    console.error(err)
    error.value = 'Unable to load dashboard statistics.'
  } finally {
    loading.value = false
  }
}

function formatActivityDate(date) {
  if (!date) return 'N/A'

  return new Date(date).toLocaleString('en-PK', {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
}

function getActivityClass(action) {
  if (action === 'CREATE') return 'activity-create'
  if (action === 'DELETE') return 'activity-delete'
  if (action === 'CHANGE_PASSWORD') return 'activity-password'
  if (action === 'UPDATE_ROLE') return 'activity-role'
  if (action === 'STOCK_ADJUSTMENT') return 'activity-stock'

  return 'activity-update'
}

function getStatusClass(status) {
  switch (status?.toLowerCase()) {
    case 'completed':
    case 'received':
      return 'status-completed'

    case 'processing':
    case 'partially_received':
      return 'status-processing'

    case 'cancelled':
      return 'status-cancelled'

    default:
      return 'status-pending'
  }
}
const monthlyChartData = computed(() => ({
  labels: monthlyPerformance.value.map((item) => {
    const [year, month] = item.month.split('-')

    return new Date(Number(year), Number(month) - 1).toLocaleDateString('en-PK', {
      month: 'short',
      year: 'numeric',
    })
  }),

  datasets: [
    {
      label: 'Sales Revenue',
      data: monthlyPerformance.value.map((item) => Number(item.sales) || 0),
      backgroundColor: '#315ee7',
      borderRadius: 6,
    },
    {
      label: 'Purchase Expenses',
      data: monthlyPerformance.value.map((item) => Number(item.purchases) || 0),
      backgroundColor: '#269b58',
      borderRadius: 6,
    },
  ],
}))

const monthlyChartOptions = {
  responsive: true,
  maintainAspectRatio: false,

  plugins: {
    legend: {
      position: 'bottom',
    },

    tooltip: {
      callbacks: {
        label(context) {
          return `${context.dataset.label}: ${formatCurrency(context.parsed.y)}`
        },
      },
    },
  },

  scales: {
    y: {
      beginAtZero: true,

      ticks: {
        callback(value) {
          return new Intl.NumberFormat('en-PK', {
            notation: 'compact',
            maximumFractionDigits: 1,
          }).format(value)
        },
      },
    },
  },
}
const stats = computed(() => [
  {
    title: 'Total Employees',
    value: dashboard.value.totalEmployees,
    icon: Users,
    color: 'blue',
  },
  {
    title: 'Total Departments',
    value: dashboard.value.totalDepartments,
    icon: Building2,
    color: 'purple',
  },
  ...(isAdmin.value
    ? [
        {
          title: 'Total Salary Expenditure',
          value: formatCurrency(dashboard.value.totalSalaryExpenditure),
          icon: Wallet,
          color: 'green',
        },
      ]
    : []),
  {
    title: 'Completed Revenue',
    value: formatCurrency(dashboard.value.totalRevenue),
    icon: DollarSign,
    color: 'orange',
  },
  {
    title: 'Total Orders',
    value: dashboard.value.totalOrders,
    icon: ShoppingCart,
    color: 'orange',
  },
  {
    title: 'Pending Orders',
    value: dashboard.value.pendingOrders,
    icon: Clock,
    color: 'purple',
  },
  {
    title: 'Completed Orders',
    value: dashboard.value.completedOrders,
    icon: CheckCircle,
    color: 'green',
  },
  {
    title: 'Low Stock Products',
    value: dashboard.value.lowStockCount,
    icon: AlertTriangle,
    color: 'red',
  },
  {
    title: 'Purchase Orders',
    value: dashboard.value.totalPurchaseOrders,
    icon: ClipboardList,
    color: 'blue',
  },
  {
    title: 'Total Purchase Value',
    value: formatCurrency(dashboard.value.totalPurchaseValue),
    icon: Wallet,
    color: 'green',
  },
  {
    title: 'Received Purchases',
    value: dashboard.value.receivedPurchaseOrders,
    icon: Package,
    color: 'purple',
  },
])

onMounted(fetchDashboard)
</script>

<template>
  <div class="dashboard-page">
    <div class="page-heading">
      <div>
        <h1>Dashboard Overview</h1>
        <p>Welcome back! Here's what's happening in your business.</p>
      </div>

      <button class="refresh-btn" @click="fetchDashboard" :disabled="loading">
        <RefreshCw :size="16" />
        {{ loading ? 'Refreshing...' : 'Refresh' }}
      </button>
    </div>

    <div v-if="error" class="error-message">
      {{ error }}
    </div>

    <!-- Statistics -->
    <div class="stats-grid">
      <div v-for="stat in stats" :key="stat.title" class="stat-card">
        <div class="stat-icon" :class="stat.color">
          <component :is="stat.icon" :size="22" />
        </div>

        <div class="stat-details">
          <p>{{ stat.title }}</p>
          <h2>{{ loading ? '...' : stat.value }}</h2>
        </div>
      </div>
    </div>

    <!-- Finance Overview -->
    <section class="finance-section">
      <div class="finance-section-heading">
        <div>
          <h2>Financial Overview</h2>
          <p>Revenue, expenses and current business profitability.</p>
        </div>
      </div>

      <div class="finance-stats-grid">
        <div class="finance-stat-card revenue-card">
          <div class="finance-stat-icon">
            <DollarSign :size="21" />
          </div>
          <div>
            <p>Total Revenue</p>
            <h3>{{ loading ? '...' : formatCurrency(financeSummary.totalRevenue) }}</h3>
          </div>
        </div>

        <div class="finance-stat-card expense-card">
          <div class="finance-stat-icon">
            <Wallet :size="21" />
          </div>
          <div>
            <p>Total Expenses</p>
            <h3>{{ loading ? '...' : formatCurrency(financeSummary.totalExpenses) }}</h3>
          </div>
        </div>

        <div v-if="isAdmin" class="finance-stat-card expense-card">
          <div class="finance-stat-icon">
            <Users :size="21" />
          </div>
          <div>
            <p>Salaries Paid</p>
            <h3>{{ loading ? '...' : formatCurrency(financeSummary.totalPayroll) }}</h3>
          </div>
        </div>

        <div
          v-if="isAdmin"
          class="finance-stat-card"
          :class="Number(financeSummary.netProfit) >= 0 ? 'profit-card' : 'loss-card'"
        >
          <div class="finance-stat-icon">
            <Activity :size="21" />
          </div>
          <div>
            <p>Net Profit / Loss</p>
            <h3>{{ loading ? '...' : formatCurrency(financeSummary.netProfit) }}</h3>
            <RouterLink to="/accounting" class="finance-link">After product costs. See details</RouterLink>
          </div>
        </div>
      </div>

      <div class="finance-analytics-grid">
        <div class="content-card finance-chart-card">
          <div class="card-heading">
            <div>
              <h3>Expenses by Category</h3>
              <p class="chart-subtitle">Breakdown of active expenses</p>
            </div>
          </div>

          <div v-if="loading" class="empty-message">Loading expense categories...</div>

          <div v-else-if="expensesByCategory.length === 0" class="empty-state">
            <Wallet :size="30" />
            <strong>No expense data available</strong>
            <p>Category-wise expenses will appear here.</p>
          </div>

          <div v-else class="finance-breakdown-list">
            <div
              v-for="item in expensesByCategory"
              :key="item.category"
              class="finance-breakdown-item"
            >
              <div class="finance-breakdown-info">
                <strong>{{ item.category }}</strong>
                <span>{{ formatCurrency(item.total) }}</span>
              </div>
              <div class="progress-track">
                <div
                  class="progress-fill expense-fill"
                  :style="{
                    width: maxCategoryExpense
                      ? (Number(item.total) / maxCategoryExpense) * 100 + '%'
                      : '0%',
                  }"
                ></div>
              </div>
            </div>
          </div>
        </div>

        <div class="content-card finance-chart-card">
          <div class="card-heading">
            <div>
              <h3>Monthly Expenses</h3>
              <p class="chart-subtitle">Expense trend over the last 6 months</p>
            </div>
            <span>Last 6 Months</span>
          </div>

          <div v-if="loading" class="empty-message">Loading monthly expenses...</div>

          <div v-else-if="monthlyExpenses.length === 0" class="empty-state">
            <Activity :size="30" />
            <strong>No monthly expense data</strong>
            <p>Monthly expense totals will appear here.</p>
          </div>

          <div v-else class="finance-breakdown-list">
            <div
              v-for="item in monthlyExpenses"
              :key="item.month"
              class="finance-breakdown-item"
            >
              <div class="finance-breakdown-info">
                <strong>
                  {{ new Date(Number(item.month.split('-')[0]), Number(item.month.split('-')[1]) - 1)
                    .toLocaleDateString('en-PK', { month: 'short', year: 'numeric' }) }}
                </strong>
                <span>{{ formatCurrency(item.total) }}</span>
              </div>
              <div class="progress-track">
                <div
                  class="progress-fill monthly-expense-fill"
                  :style="{
                    width: maxMonthlyExpense
                      ? (Number(item.total) / maxMonthlyExpense) * 100 + '%'
                      : '0%',
                  }"
                ></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- Analytics -->
    <div class="content-grid">
      <div class="content-card">
        <div class="card-heading">
          <h3>Employees by Department</h3>
          <span>Live data</span>
        </div>

        <div v-if="loading" class="empty-message">Loading department data...</div>

        <div
          v-else-if="Object.keys(dashboard.departmentBreakdown || {}).length === 0"
          class="empty-message"
        >
          No department data available.
        </div>

        <div v-else class="department-list">
          <div
            v-for="(count, department) in dashboard.departmentBreakdown"
            :key="department"
            class="department-item"
          >
            <div class="department-info">
              <strong>{{ department }}</strong>
              <span>{{ count }} employees</span>
            </div>

            <div class="progress-track">
              <div
                class="progress-fill"
                :style="{
                  width: maxDepartmentEmployees
                    ? (Number(count) / maxDepartmentEmployees) * 100 + '%'
                    : '0%',
                }"
              ></div>
            </div>
          </div>
        </div>
      </div>

      <div v-if="isAdmin" class="content-card">
        <div class="card-heading">
          <h3>Salary by Department</h3>
          <span>Live data</span>
        </div>

        <div v-if="loading" class="empty-message">Loading salary data...</div>

        <div v-else-if="salaryByDepartment.length === 0" class="empty-message">
          No salary data available.
        </div>

        <div v-else class="department-list">
          <div v-for="item in salaryByDepartment" :key="item.department" class="department-item">
            <div class="department-info">
              <strong>{{ item.department }}</strong>
              <span>{{ formatCurrency(item.totalSalary) }}</span>
            </div>

            <div class="progress-track">
              <div
                class="progress-fill salary-fill"
                :style="{
                  width: maxDepartmentSalary
                    ? (Number(item.totalSalary) / maxDepartmentSalary) * 100 + '%'
                    : '0%',
                }"
              ></div>
            </div>
          </div>
        </div>
      </div>
      <!-- Monthly Business Performance -->
      <div class="content-card monthly-performance-card">
        <div class="card-heading">
          <div>
            <h3>Monthly Business Performance</h3>
            <p class="chart-subtitle">Sales revenue compared with purchase expenses</p>
          </div>

          <span>Last 6 Months</span>
        </div>

        <div v-if="loading" class="empty-message">Loading monthly performance...</div>

        <div v-else-if="monthlyPerformance.length === 0" class="empty-state">
          <Activity :size="30" />
          <strong>No monthly data available</strong>
          <p>Sales and purchase analytics will appear here.</p>
        </div>

        <div v-else class="monthly-chart-wrapper">
          <Bar :data="monthlyChartData" :options="monthlyChartOptions" />
        </div>
      </div>
      <!-- Low Stock Alerts -->
      <div class="content-card low-stock-card">
        <div class="card-heading">
          <div class="heading-title">
            <AlertTriangle :size="19" class="warning-icon" />
            <h3>Low Stock Alerts</h3>
          </div>

          <span class="count-badge"> {{ dashboard.lowStockCount || 0 }} Products </span>
        </div>

        <div v-if="loading" class="empty-message">Loading inventory...</div>

        <div v-else-if="!dashboard.lowStockProducts?.length" class="empty-state success-state">
          <CheckCircle :size="30" />
          <strong>Inventory looks good!</strong>
          <p>No products are currently below their stock threshold.</p>
        </div>

        <div v-else class="low-stock-list">
          <div
            v-for="product in dashboard.lowStockProducts"
            :key="product.id"
            class="low-stock-item"
          >
            <div class="product-icon">
              <Package :size="19" />
            </div>

            <div class="product-details">
              <strong>{{ product.name }}</strong>
              <small>SKU: {{ product.sku }}</small>
            </div>

            <div class="stock-details">
              <strong>{{ product.stockQuantity }}</strong>
              <small>Min: {{ product.lowStockThreshold }}</small>
            </div>
          </div>
        </div>
      </div>

      <!-- Recent Orders -->
      <div class="content-card recent-orders-card">
        <div class="card-heading">
          <div class="heading-title">
            <ClipboardList :size="19" />
            <h3>Recent Orders</h3>
          </div>

          <span>Latest 5 orders</span>
        </div>

        <div v-if="loading" class="empty-message">Loading recent orders...</div>

        <div v-else-if="!dashboard.recentOrders?.length" class="empty-state">
          <ShoppingCart :size="30" />
          <strong>No orders available</strong>
          <p>New orders will appear here.</p>
        </div>

        <div v-else class="recent-orders-list">
          <div v-for="order in dashboard.recentOrders" :key="order.id" class="recent-order-item">
            <div class="order-icon">
              <ShoppingCart :size="18" />
            </div>

            <div class="order-details">
              <strong>Order #{{ order.id }}</strong>
              <small>{{ order.customerName }}</small>
              <small>{{ formatDate(order.orderDate) }}</small>
            </div>

            <div class="order-summary">
              <strong>{{ formatCurrency(order.totalAmount) }}</strong>
              <span class="status-badge" :class="getStatusClass(order.status)">
                {{ order.status }}
              </span>
            </div>
          </div>
        </div>
      </div>

      <!-- Recent Purchases -->
      <div class="content-card recent-orders-card">
        <div class="card-heading">
          <div class="heading-title">
            <Package :size="19" />
            <h3>Recent Purchases</h3>
          </div>

          <span>Latest 5 purchases</span>
        </div>

        <div v-if="loading" class="empty-message">Loading recent purchases...</div>

        <div v-else-if="!dashboard.recentPurchases?.length" class="empty-state">
          <Package :size="30" />
          <strong>No purchases available</strong>
          <p>New purchase orders will appear here.</p>
        </div>

        <div v-else class="recent-orders-list">
          <div
            v-for="purchase in dashboard.recentPurchases"
            :key="purchase.id"
            class="recent-order-item"
          >
            <div class="order-icon">
              <ClipboardList :size="18" />
            </div>

            <div class="order-details">
              <strong>Purchase #{{ purchase.id }}</strong>
              <small>{{ purchase.supplierName }}</small>
              <small>
                {{ formatDate(purchase.createdAt) }}
                · {{ purchase.itemCount }} items
              </small>
            </div>

            <div class="order-summary">
              <strong>{{ formatCurrency(purchase.totalAmount) }}</strong>
              <span class="status-badge" :class="getStatusClass(purchase.status)">
                {{ purchase.status.replaceAll('_', ' ') }}
              </span>
            </div>
          </div>
        </div>
      </div>
      <!-- Top Customers -->
      <div class="content-card analytics-list-card">
        <div class="card-heading">
          <div class="heading-title">
            <Trophy :size="19" />
            <h3>Top Customers</h3>
          </div>

          <span>Top 5 by order value</span>
        </div>

        <div v-if="loading" class="empty-message">Loading top customers...</div>

        <div v-else-if="!topCustomers.length" class="empty-state">
          <Users :size="30" />
          <strong>No customer sales data</strong>
          <p>Customer order performance will appear here.</p>
        </div>

        <div v-else class="analytics-list">
          <div
            v-for="(customer, index) in topCustomers"
            :key="customer.customerId"
            class="analytics-item"
          >
            <div class="analytics-rank">
              {{ index + 1 }}
            </div>

            <div class="analytics-details">
              <strong>{{ customer.customerName }}</strong>
              <small>{{ customer.email }}</small>
              <small>{{ customer.totalOrders }} orders</small>
            </div>

            <div class="analytics-value">
              <strong>{{ formatCurrency(customer.totalSpent) }}</strong>
              <small>Total value</small>
            </div>
          </div>
        </div>
      </div>

      <!-- Best-Selling Products -->
      <div class="content-card analytics-list-card">
        <div class="card-heading">
          <div class="heading-title">
            <Package :size="19" />
            <h3>Best-Selling Products</h3>
          </div>

          <span>Top 5 by units sold</span>
        </div>

        <div v-if="loading" class="empty-message">Loading best-selling products...</div>

        <div v-else-if="!bestSellingProducts.length" class="empty-state">
          <Package :size="30" />
          <strong>No product sales data</strong>
          <p>Completed order product sales will appear here.</p>
        </div>

        <div v-else class="analytics-list">
          <div
            v-for="(product, index) in bestSellingProducts"
            :key="product.productId"
            class="analytics-item"
          >
            <div class="analytics-rank">
              {{ index + 1 }}
            </div>

            <div class="analytics-details">
              <strong>{{ product.productName }}</strong>
              <small>SKU: {{ product.sku }}</small>
              <small>{{ product.unitsSold }} units sold</small>
            </div>

            <div class="analytics-value">
              <strong>{{ formatCurrency(product.revenue) }}</strong>
              <small>Revenue</small>
            </div>
          </div>
        </div>
      </div>
      <!-- Welcome -->
      <div class="content-card welcome-card">
        <div class="card-heading">
          <h3>BusinessPulse</h3>
        </div>

        <div class="welcome-content">
          <h2>Your business at a glance.</h2>

          <p>
            Manage employees, departments, customers, inventory and orders from one central
            dashboard.
          </p>

          <div class="welcome-icon">
            <Building2 :size="40" />
          </div>
        </div>
      </div>

      <!-- Recent Activities -->
      <div v-if="isAdmin" class="content-card recent-activities-card">
        <div class="card-heading">
          <div class="heading-title">
            <Activity :size="19" />
            <h3>Recent Activities</h3>
          </div>

          <span>Latest 5 activities</span>
        </div>

        <div v-if="loading" class="empty-message">Loading recent activities...</div>

        <div v-else-if="recentActivities.length === 0" class="empty-message">
          No recent activities available.
        </div>

        <div v-else class="recent-activity-list">
          <div v-for="activity in recentActivities" :key="activity.id" class="recent-activity-item">
            <div class="activity-icon">
              <Activity :size="18" />
            </div>

            <div class="activity-details">
              <strong>{{ activity.performedBy }}</strong>
              <p>{{ activity.description }}</p>

              <small>
                {{ activity.entityType }}
                ·
                {{ formatActivityDate(activity.createdAt) }}
              </small>
            </div>

            <span class="activity-badge" :class="getActivityClass(activity.action)">
              {{ activity.action }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dashboard-page {
  max-width: 1500px;
  margin: auto;
  color: #172033;
}

.page-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
  gap: 15px;
}

.page-heading h1 {
  font-size: 27px;
  margin: 0 0 7px;
}

.page-heading p {
  color: #8993a5;
  font-size: 13px;
  margin: 0;
}

.refresh-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  background: white;
  border: 1px solid #e5eaf1;
  border-radius: 8px;
  padding: 10px 14px;
  cursor: pointer;
  transition: 0.2s;
}

.refresh-btn:hover {
  background: #f7f9fc;
}

.refresh-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
  gap: 18px;
  margin-bottom: 24px;
}

.stat-card,
.content-card {
  background: white;
  border: 1px solid #e9edf4;
  border-radius: 12px;
  padding: 21px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 15px;
  min-width: 0;
}

.stat-icon {
  width: 46px;
  height: 46px;
  flex-shrink: 0;
  border-radius: 10px;
  display: grid;
  place-items: center;
}

.stat-icon.blue {
  background: #edf2ff;
  color: #315ee7;
}

.stat-icon.purple {
  background: #f3edff;
  color: #8055cc;
}

.stat-icon.green {
  background: #eaf8ef;
  color: #269b58;
}

.stat-icon.orange {
  background: #fff3e8;
  color: #df8735;
}

.stat-icon.red {
  background: #fff0f0;
  color: #dc4444;
}

.stat-card p {
  color: #8993a5;
  font-size: 12px;
  margin: 0 0 6px;
}

.stat-card h2 {
  font-size: 20px;
  margin: 0;
  overflow-wrap: anywhere;
}

.content-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.card-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 23px;
  gap: 10px;
}

.card-heading h3 {
  font-size: 15px;
  margin: 0;
}

.card-heading > span {
  color: #269b58;
  background: #eaf8ef;
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 10px;
  white-space: nowrap;
}

.heading-title {
  display: flex;
  align-items: center;
  gap: 9px;
}

.department-item {
  margin-bottom: 20px;
}

.department-item:last-child {
  margin-bottom: 0;
}

.department-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 9px;
  font-size: 12px;
}

.department-info span {
  color: #8993a5;
  text-align: right;
}

.progress-track {
  height: 8px;
  background: #edf0f5;
  border-radius: 20px;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  background: #315ee7;
  border-radius: 20px;
  transition: width 0.4s ease;
}

.salary-fill {
  background: #269b58;
}

.welcome-card,
.recent-activities-card {
  grid-column: 1 / -1;
}

.welcome-content h2 {
  font-size: 22px;
  margin-top: 12px;
}

.welcome-content p {
  color: #8993a5;
  line-height: 1.7;
  font-size: 13px;
}

.welcome-icon {
  margin-top: 25px;
  color: #315ee7;
  background: #edf2ff;
  width: 75px;
  height: 75px;
  display: grid;
  place-items: center;
  border-radius: 18px;
}

.empty-message {
  color: #8993a5;
  font-size: 13px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  gap: 9px;
  padding: 28px 12px;
  color: #8993a5;
}

.empty-state strong {
  color: #344054;
  font-size: 13px;
}

.empty-state p {
  margin: 0;
  font-size: 12px;
}

.success-state {
  color: #269b58;
}

.warning-icon {
  color: #df8735;
}

.count-badge {
  color: #c46a18 !important;
  background: #fff3e8 !important;
}

.low-stock-list,
.recent-orders-list,
.recent-activity-list {
  display: flex;
  flex-direction: column;
}

.low-stock-item,
.recent-order-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 0;
  border-bottom: 1px solid #e9edf4;
}

.low-stock-item:last-child,
.recent-order-item:last-child {
  border-bottom: none;
}

.product-icon,
.order-icon {
  width: 38px;
  height: 38px;
  min-width: 38px;
  display: grid;
  place-items: center;
  border-radius: 10px;
}

.product-icon {
  background: #fff3e8;
  color: #df8735;
}

.order-icon {
  background: #edf2ff;
  color: #315ee7;
}

.product-details,
.order-details {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.product-details strong,
.order-details strong {
  font-size: 13px;
  overflow-wrap: anywhere;
}

.product-details small,
.order-details small {
  color: #8993a5;
  font-size: 11px;
}

.stock-details,
.order-summary {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
  white-space: nowrap;
}

.stock-details strong,
.order-summary > strong {
  font-size: 13px;
}

.stock-details small {
  color: #df8735;
  font-size: 10px;
}

.status-badge {
  padding: 4px 8px;
  border-radius: 20px;
  font-size: 10px;
  font-weight: 700;
}

.status-pending {
  background: #fff3e8;
  color: #c46a18;
}

.status-processing {
  background: #edf2ff;
  color: #315ee7;
}

.status-completed {
  background: #eaf8ef;
  color: #269b58;
}

.status-cancelled {
  background: #fff0f0;
  color: #c03939;
}

.recent-activity-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 15px 0;
  border-bottom: 1px solid #e9edf4;
}

.recent-activity-item:last-child {
  border-bottom: none;
}

.activity-icon {
  width: 38px;
  height: 38px;
  min-width: 38px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: #edf2ff;
  color: #315ee7;
}

.activity-details {
  flex: 1;
  min-width: 0;
}

.activity-details strong {
  font-size: 13px;
}

.activity-details p {
  margin: 5px 0;
  font-size: 12px;
  color: #475569;
  overflow-wrap: anywhere;
}

.activity-details small {
  font-size: 11px;
  color: #8993a5;
}

.activity-badge {
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 10px;
  font-weight: 700;
  white-space: nowrap;
}

.activity-create {
  background: #eaf8ef;
  color: #269b58;
}

.activity-update {
  background: #edf2ff;
  color: #315ee7;
}

.activity-delete {
  background: #fff1f1;
  color: #c03939;
}

.activity-password {
  background: #fff3e8;
  color: #df8735;
}

.activity-role {
  background: #f3edff;
  color: #8055cc;
}

.activity-stock {
  background: #fff3e8;
  color: #c46a18;
}

.error-message {
  background: #fff1f1;
  color: #c03939;
  padding: 12px;
  border-radius: 8px;
  margin-bottom: 15px;
}
.monthly-performance-card {
  grid-column: 1 / -1;
}

.chart-subtitle {
  color: #8993a5;
  font-size: 11px;
  margin: 6px 0 0;
}

.monthly-chart-wrapper {
  position: relative;
  width: 100%;
  height: 320px;
}
.analytics-list {
  display: flex;
  flex-direction: column;
}

.analytics-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid #e9edf4;
}

.analytics-item:last-child {
  border-bottom: none;
}

.analytics-rank {
  width: 32px;
  height: 32px;
  min-width: 32px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: #edf2ff;
  color: #315ee7;
  font-size: 13px;
  font-weight: 700;
}

.analytics-details {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.analytics-details strong {
  font-size: 13px;
  overflow-wrap: anywhere;
}

.analytics-details small,
.analytics-value small {
  font-size: 11px;
  color: #8993a5;
}

.analytics-value {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
  text-align: right;
  white-space: nowrap;
}

.analytics-value strong {
  font-size: 13px;
}
@media (max-width: 700px) {
  .monthly-performance-card {
    grid-column: auto;
  }

  .monthly-chart-wrapper {
    height: 260px;
  }
}
@media (max-width: 700px) {
  .content-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .welcome-card,
  .recent-activities-card {
    grid-column: auto;
  }

  .page-heading {
    align-items: flex-start;
  }
}

@media (max-width: 600px) {
  .recent-activity-item {
    flex-wrap: wrap;
  }
}

/* Finance analytics */
.finance-section {
  margin: 8px 0 26px;
}

.finance-section-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.finance-section-heading h2 {
  margin: 0 0 5px;
  font-size: 19px;
  color: #172033;
}

.finance-section-heading p {
  margin: 0;
  color: #8993a5;
  font-size: 12px;
}

.finance-stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 18px;
  margin-bottom: 20px;
}

.finance-stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
  padding: 19px;
  background: #fff;
  border: 1px solid #e9edf4;
  border-radius: 12px;
}

.finance-stat-icon {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: 10px;
}

.finance-stat-card p {
  margin: 0 0 6px;
  color: #8993a5;
  font-size: 12px;
}

.finance-stat-card h3 {
  margin: 0;
  font-size: 19px;
  overflow-wrap: anywhere;
}

.finance-link {
  display: inline-block;
  margin-top: 5px;
  color: #64748b;
  font-size: 11px;
}

.revenue-card .finance-stat-icon {
  color: #269b58;
  background: #eaf8ef;
}

.expense-card .finance-stat-icon {
  color: #df8735;
  background: #fff3e8;
}

.profit-card .finance-stat-icon {
  color: #269b58;
  background: #eaf8ef;
}

.loss-card .finance-stat-icon {
  color: #c03939;
  background: #fff0f0;
}

.loss-card h3 {
  color: #c03939;
}

.finance-analytics-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.finance-chart-card {
  min-width: 0;
}

.finance-breakdown-list {
  display: flex;
  flex-direction: column;
  gap: 19px;
}

.finance-breakdown-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
  font-size: 12px;
}

.finance-breakdown-info strong {
  overflow-wrap: anywhere;
}

.finance-breakdown-info span {
  color: #64748b;
  text-align: right;
  white-space: nowrap;
}

.expense-fill {
  background: #df8735;
}

.monthly-expense-fill {
  background: #8055cc;
}

@media (max-width: 900px) {
  .finance-stats-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 700px) {
  .finance-analytics-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

</style>
