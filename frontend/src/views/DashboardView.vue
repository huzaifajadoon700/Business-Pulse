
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
} from 'lucide-vue-next'

import api from '../services/api'
import { useAuth } from '../stores/auth'

const { user } = useAuth()

const loading = ref(false)
const error = ref('')

const dashboard = ref({
  totalEmployees: 0,
  totalDepartments: 0,
  departmentBreakdown: {},
  totalSalaryExpenditure: 0,
  totalOrders: 0,
  totalRevenue: 0,
  pendingOrders: 0,
  completedOrders: 0,
})

const salaryByDepartment = ref([])
const recentActivities = ref([])

const isAdmin = computed(() => user.value?.role === 'ADMIN')

const formatCurrency = (amount) => {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 0,
  }).format(Number(amount) || 0)
}

const maxDepartmentSalary = computed(() => {
  return Math.max(
    0,
    ...salaryByDepartment.value.map(
      item => Number(item.totalSalary) || 0
    )
  )
})

const maxDepartmentEmployees = computed(() => {
  return Math.max(
    0,
    ...Object.values(dashboard.value.departmentBreakdown).map(Number)
  )
})

// Fetch dashboard data
async function fetchDashboard() {
  loading.value = true
  error.value = ''

  try {
    const [summaryResponse, salaryResponse] = await Promise.all([
      api.get('/dashboard/summary'),
      api.get('/dashboard/salary-by-department'),
    ])

    dashboard.value = {
      ...dashboard.value,
      ...summaryResponse.data,
    }

    salaryByDepartment.value = salaryResponse.data

    // Fetch recent activities only for ADMIN
    if (isAdmin.value) {
      try {
        const activityResponse = await api.get('/activity-logs')
        recentActivities.value = activityResponse.data.slice(0, 5)
      } catch (activityError) {
        console.error(
          'Unable to load recent activities:',
          activityError
        )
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

// Format activity date
function formatActivityDate(date) {
  if (!date) return 'N/A'

  return new Date(date).toLocaleString('en-PK', {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
}

// Activity badge styling
function getActivityClass(action) {
  if (action === 'CREATE') return 'activity-create'
  if (action === 'DELETE') return 'activity-delete'
  if (action === 'CHANGE_PASSWORD') return 'activity-password'
  if (action === 'UPDATE_ROLE') return 'activity-role'

  return 'activity-update'
}

// Dashboard statistics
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
  {
    title: 'Total Salary Expenditure',
    value: formatCurrency(dashboard.value.totalSalaryExpenditure),
    icon: Wallet,
    color: 'green',
  },
  {
    title: 'Total Revenue',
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
])

onMounted(fetchDashboard)
</script>

<template>
  <div class="dashboard-page">

    <!-- Page Heading -->
    <div class="page-heading">
      <div>
        <h1>Dashboard Overview</h1>
        <p>Welcome back! Here's what's happening in your business.</p>
      </div>

      <button
        class="refresh-btn"
        @click="fetchDashboard"
        :disabled="loading"
      >
        <RefreshCw :size="16" />
        {{ loading ? 'Refreshing...' : 'Refresh' }}
      </button>
    </div>

    <!-- Error Message -->
    <div v-if="error" class="error-message">
      {{ error }}
    </div>

    <!-- Statistics Cards -->
    <div class="stats-grid">
      <div
        v-for="stat in stats"
        :key="stat.title"
        class="stat-card"
      >
        <div class="stat-icon" :class="stat.color">
          <component :is="stat.icon" :size="22" />
        </div>

        <div class="stat-details">
          <p>{{ stat.title }}</p>
          <h2>{{ loading ? '...' : stat.value }}</h2>
        </div>
      </div>
    </div>

    <!-- Analytics -->
    <div class="content-grid">

      <!-- Employees by Department -->
      <div class="content-card">
        <div class="card-heading">
          <h3>Employees by Department</h3>
          <span>Live data</span>
        </div>

        <div v-if="loading" class="empty-message">
          Loading department data...
        </div>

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

      <!-- Salary by Department -->
      <div class="content-card">
        <div class="card-heading">
          <h3>Salary by Department</h3>
          <span>Live data</span>
        </div>

        <div v-if="loading" class="empty-message">
          Loading salary data...
        </div>

        <div
          v-else-if="salaryByDepartment.length === 0"
          class="empty-message"
        >
          No salary data available.
        </div>

        <div v-else class="department-list">
          <div
            v-for="item in salaryByDepartment"
            :key="item.department"
            class="department-item"
          >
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

      <!-- Welcome Card -->
      <div class="content-card welcome-card">
        <div class="card-heading">
          <h3>BusinessPulse</h3>
        </div>

        <div class="welcome-content">
          <h2>Your business at a glance.</h2>

          <p>
            Manage employees, departments, customers and orders from one
            central dashboard.
          </p>

          <div class="welcome-icon">
            <Building2 :size="40" />
          </div>
        </div>
      </div>

      <!-- Recent Activities - ADMIN Only -->
      <div v-if="isAdmin" class="content-card recent-activities-card">

        <div class="card-heading">
          <h3>Recent Activities</h3>
          <span>Latest 5 activities</span>
        </div>

        <div v-if="loading" class="empty-message">
          Loading recent activities...
        </div>

        <div
          v-else-if="recentActivities.length === 0"
          class="empty-message"
        >
          No recent activities available.
        </div>

        <div v-else class="recent-activity-list">
          <div
            v-for="activity in recentActivities"
            :key="activity.id"
            class="recent-activity-item"
          >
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

            <span
              class="activity-badge"
              :class="getActivityClass(activity.action)"
            >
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

.card-heading span {
  color: #269b58;
  background: #eaf8ef;
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 10px;
  white-space: nowrap;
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

.welcome-card {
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

/* Recent Activities */
.recent-activities-card {
  grid-column: 1 / -1;
}

.recent-activity-list {
  display: flex;
  flex-direction: column;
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

.error-message {
  background: #fff1f1;
  color: #c03939;
  padding: 12px;
  border-radius: 8px;
  margin-bottom: 15px;
}

@media (max-width: 700px) {
  .content-grid {
    grid-template-columns: 1fr;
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
</style>
