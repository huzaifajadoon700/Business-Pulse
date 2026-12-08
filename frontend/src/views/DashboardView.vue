<script setup>
import { ref, onMounted } from 'vue'
import { Users, Building2, DollarSign, ShoppingCart, RefreshCw } from 'lucide-vue-next'

import api from '../services/api'

const loading = ref(false)
const error = ref('')

const dashboard = ref({
  totalEmployees: 0,
  totalDepartments: 0,
  departmentBreakdown: {},
})

async function fetchDashboard() {
  loading.value = true
  error.value = ''

  try {
    const response = await api.get('/dashboard/summary')
    dashboard.value = response.data
  } catch (err) {
    console.error(err)
    error.value = 'Unable to load dashboard statistics.'
  } finally {
    loading.value = false
  }
}

const stats = [
  {
    title: 'Total Employees',
    get value() {
      return dashboard.value.totalEmployees
    },
    icon: Users,
    color: 'blue',
  },
  {
    title: 'Total Departments',
    get value() {
      return dashboard.value.totalDepartments
    },
    icon: Building2,
    color: 'purple',
  },
  {
    title: 'Total Revenue',
    value: 'Coming soon',
    icon: DollarSign,
    color: 'green',
  },
  {
    title: 'Total Orders',
    value: 'Coming soon',
    icon: ShoppingCart,
    color: 'orange',
  },
]

onMounted(fetchDashboard)
</script>

<template>
  <div class="dashboard-page">
    <div class="page-heading">
      <div>
        <h1>Dashboard Overview</h1>
        <p>Welcome back! Here's what's happening in your business.</p>
      </div>

      <button class="refresh-btn" @click="fetchDashboard">
        <RefreshCw :size="16" />
        Refresh
      </button>
    </div>

    <div v-if="error" class="error-message">
      {{ error }}
    </div>

    <div class="stats-grid">
      <div v-for="stat in stats" :key="stat.title" class="stat-card">
        <div class="stat-icon" :class="stat.color">
          <component :is="stat.icon" :size="22" />
        </div>

        <div>
          <p>{{ stat.title }}</p>
          <h2>
            {{
              (loading && stat.title.includes('Employee')) ||
              (loading && stat.title.includes('Department'))
                ? '...'
                : stat.value
            }}
          </h2>
        </div>
      </div>
    </div>

    <div class="content-grid">
      <div class="content-card">
        <div class="card-heading">
          <h3>Employees by Department</h3>
          <span>Live data</span>
        </div>

        <div v-if="loading" class="empty-message">Loading department data...</div>

        <div
          v-else-if="Object.keys(dashboard.departmentBreakdown).length === 0"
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
                  width: (count / dashboard.totalEmployees) * 100 + '%',
                }"
              ></div>
            </div>
          </div>
        </div>
      </div>

      <div class="content-card">
        <div class="card-heading">
          <h3>BusinessPulse</h3>
        </div>

        <div class="welcome-content">
          <h2>Your business at a glance.</h2>
          <p>Manage employees, departments, customers and orders from one central dashboard.</p>
          <div class="welcome-icon">
            <Building2 :size="40" />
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
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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
}

.stat-icon {
  width: 46px;
  height: 46px;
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
  font-size: 23px;
  margin: 0;
}

.content-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 20px;
}

.card-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 23px;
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
}

.department-item {
  margin-bottom: 20px;
}

.department-info {
  display: flex;
  justify-content: space-between;
  margin-bottom: 9px;
  font-size: 12px;
}

.department-info span {
  color: #8993a5;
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

.error-message {
  background: #fff1f1;
  color: #c03939;
  padding: 12px;
  border-radius: 8px;
  margin-bottom: 15px;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 700px) {
  .stats-grid,
  .content-grid {
    grid-template-columns: 1fr;
  }

  .page-heading {
    align-items: flex-start;
  }
}
</style>
