<script setup>
import { Users, ShoppingCart, DollarSign, UserRound, TrendingUp } from 'lucide-vue-next'

const stats = [
  {
    title: 'Total Revenue',
    value: '$24,500',
    change: '+12.5%',
    icon: DollarSign,
  },
  {
    title: 'Total Employees',
    value: '128',
    change: '+4.2%',
    icon: Users,
  },
  {
    title: 'Total Customers',
    value: '845',
    change: '+8.7%',
    icon: UserRound,
  },
  {
    title: 'Total Orders',
    value: '1,240',
    change: '+10.3%',
    icon: ShoppingCart,
  },
]
</script>

<template>
  <div class="dashboard">
    <div class="page-heading">
      <div>
        <h1>Dashboard Overview</h1>
        <p>Welcome back! Here's what's happening in your business.</p>
      </div>

      <button class="date-button">Last 30 days</button>
    </div>

    <div class="stats-grid">
      <div v-for="stat in stats" :key="stat.title" class="stat-card">
        <div class="stat-top">
          <span>{{ stat.title }}</span>

          <div class="stat-icon">
            <component :is="stat.icon" :size="20" />
          </div>
        </div>

        <h2>{{ stat.value }}</h2>

        <div class="stat-change">
          <TrendingUp :size="15" />
          <strong>{{ stat.change }}</strong>
          <span>vs previous period</span>
        </div>
      </div>
    </div>

    <div class="welcome-card">
      <div>
        <span class="welcome-label">BUSINESS ANALYTICS</span>
        <h2>Your business at a glance.</h2>
        <p>Manage employees, customers and orders from one central workspace.</p>
      </div>
      <div class="welcome-icon">
        <TrendingUp :size="55" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
  margin-bottom: 28px;
}

h1 {
  font-size: 25px;
  color: #0f172a;
  margin: 0;
}

.page-heading p {
  color: #64748b;
  font-size: 13px;
  margin-top: 8px;
}

.date-button {
  padding: 10px 15px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: white;
  color: #334155;
  cursor: pointer;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.stat-card {
  background: white;
  border: 1px solid #e8edf3;
  border-radius: 12px;
  padding: 20px;
}

.stat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #64748b;
  font-size: 13px;
}

.stat-icon {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: #eff6ff;
  color: #2563eb;
}

.stat-card h2 {
  margin: 18px 0 12px;
  font-size: 27px;
  color: #0f172a;
}

.stat-change {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: #16a34a;
}

.stat-change span {
  color: #94a3b8;
}

.welcome-card {
  margin-top: 25px;
  padding: 35px;
  border-radius: 14px;
  background: linear-gradient(115deg, #172b4d, #2563eb);
  color: white;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.welcome-label {
  font-size: 11px;
  letter-spacing: 1.5px;
  color: #bfdbfe;
}

.welcome-card h2 {
  font-size: 25px;
  margin: 12px 0;
}

.welcome-card p {
  font-size: 13px;
  color: #dbeafe;
}

.welcome-icon {
  opacity: 0.65;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 550px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }

  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .welcome-icon {
    display: none;
  }
}
</style>
