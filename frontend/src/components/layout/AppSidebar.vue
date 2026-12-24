<script setup>
import {
  LayoutDashboard,
  Users,
  Building2,
  ShoppingCart,
  UserRound,
  ChartNoAxesCombined,
  Settings,
  Activity,
  Package,
  Tags,
  Boxes,
  ClipboardList,
  Truck,
  Receipt,
  FileText,
  Banknote,
  Landmark,
} from 'lucide-vue-next'

import { useRoute } from 'vue-router'
import { computed } from 'vue'
import { useAuth } from '../../stores/auth'

const route = useRoute()
const { user } = useAuth()

const menuItems = [
  { name: 'Dashboard', path: '/', icon: LayoutDashboard },
  { name: 'Employees', path: '/employees', icon: Users, adminOnly: true },
  { name: 'Payroll', path: '/payroll', icon: Banknote, adminOnly: true },
  { name: 'Departments', path: '/departments', icon: Building2 },
  { name: 'Customers', path: '/customers', icon: UserRound },
  { name: 'Orders', path: '/orders', icon: ShoppingCart },
  { name: 'Invoices', path: '/invoices', icon: FileText },
  { name: 'Accounting', path: '/accounting', icon: Landmark, adminOnly: true },
  { name: 'Reports', path: '/reports', icon: ChartNoAxesCombined },
  { name: 'Users', path: '/users', icon: Users, adminOnly: true },
  { name: 'Products', path: '/products', icon: Package },
  { name: 'Categories', path: '/product-categories', icon: Tags },
  { name: 'Inventory', path: '/inventory', icon: Boxes },
  { name: 'Stock Reports', path: '/stock-reports', icon: ClipboardList },
  { name: 'Suppliers', path: '/suppliers', icon: Truck },
  { name: 'Purchases', path: '/purchases', icon: ShoppingCart },
  { name: 'Expenses', path: '/expenses', icon: Receipt },
  { name: 'Expense Categories', path: '/expense-categories', icon: Tags },
  {
    name: 'Activity Logs',
    path: '/activity-logs',
    icon: Activity,
    adminOnly: true,
  },
]

const visibleMenuItems = computed(() => {
  return menuItems.filter((item) => {
    if (item.adminOnly) {
      return user.value?.role === 'ADMIN'
    }
    return true
  })
})

const userInitials = computed(() => {
  const name = user.value?.fullName || 'BusinessPulse'

  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join('')
})

const userRole = computed(() => user.value?.role || 'USER')
</script>

<template>
  <aside class="sidebar">
    <!-- Brand -->
    <div class="brand">
      <div class="brand-icon">
        <Activity :size="23" />
      </div>
      <span>BusinessPulse</span>
    </div>

    <!-- Workspace Navigation -->
    <div class="menu-heading">WORKSPACE</div>

    <nav class="navigation">
      <RouterLink
        v-for="item in visibleMenuItems"
        :key="item.path"
        :to="item.path"
        class="nav-link"
        :class="{ active: route.path === item.path }"
      >
        <component :is="item.icon" :size="19" />
        <span>{{ item.name }}</span>
      </RouterLink>
    </nav>

    <!-- Bottom Section -->
    <div class="sidebar-bottom">
      <div class="menu-heading">PREFERENCES</div>

      <RouterLink to="/settings" class="nav-link" :class="{ active: route.path === '/settings' }">
        <Settings :size="19" />
        <span>Settings</span>
      </RouterLink>

      <!-- Logged-in User -->
      <div class="workspace-card">
        <div class="workspace-avatar">
          {{ userInitials }}
        </div>

        <div class="workspace-info">
          <strong>
            {{ user?.fullName || 'BusinessPulse User' }}
          </strong>
          <small>{{ userRole }} Account</small>
        </div>
      </div>
    </div>
  </aside>
</template>

<style scoped>
.sidebar {
  width: 255px;
  min-width: 255px;
  height: 100vh;
  box-sizing: border-box;
  flex-shrink: 0;

  position: sticky;
  top: 0;

  display: flex;
  flex-direction: column;

  padding: 25px 16px 12px;
  background: #101b33;
  color: #cbd5e1;

  overflow: hidden;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 10px;
  color: white;
  font-size: 20px;
  font-weight: 700;
  margin-bottom: 35px;
  flex-shrink: 0;
}

.brand-icon {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: #2563eb;
  color: white;
  flex-shrink: 0;
}

.menu-heading {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #8190a9;
  padding: 0 12px;
  margin-bottom: 12px;
  flex-shrink: 0;
}

.navigation {
  display: flex;
  flex-direction: column;
  gap: 6px;

  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;

  scrollbar-width: thin;
  scrollbar-color: #34445f transparent;
}

.navigation::-webkit-scrollbar {
  width: 5px;
}

.navigation::-webkit-scrollbar-thumb {
  background: #34445f;
  border-radius: 10px;
}

.nav-link {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 12px;
  min-height: 43px;
  box-sizing: border-box;
  flex-shrink: 0;

  border-radius: 8px;
  color: #cbd5e1;
  text-decoration: none;
  font-size: 14px;
  transition: 0.2s;
}

.nav-link:hover {
  background: #1e2d49;
  color: white;
}

.nav-link.active {
  background: #263b60;
  color: white;
}

.sidebar-bottom {
  margin-top: 12px;
  flex-shrink: 0;
}

.workspace-card {
  display: flex;
  align-items: center;
  gap: 11px;
  margin-top: 25px;
  padding: 14px 9px 4px;
  border-top: 1px solid #34445f;
  min-width: 0;
}

.workspace-avatar {
  width: 35px;
  height: 35px;
  min-width: 35px;
  display: grid;
  place-items: center;
  background: #2563eb;
  color: white;
  border-radius: 9px;
  font-weight: 700;
  font-size: 12px;
}

.workspace-info {
  min-width: 0;
  overflow: hidden;
}

.workspace-card strong {
  display: block;
  color: white;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workspace-card small {
  display: block;
  color: #94a3b8;
  font-size: 10px;
  margin-top: 4px;
}

@media (max-width: 768px) {
  .sidebar {
    display: none;
  }
}
</style>
