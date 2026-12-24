
<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  Search,
  ChevronDown,
  Menu,
  LogOut,
  UserRound,
  X,
  ArrowRight,
  Bell,
  Check,
  CheckCheck,
  RefreshCw,
  Package,
  ShoppingCart,
  AlertTriangle,
  Info,
} from 'lucide-vue-next'

import { useAuth } from '../../stores/auth'
import api from '../../services/api'

defineEmits(['toggle-sidebar'])

const router = useRouter()
const { user, logout } = useAuth()

const profileMenuOpen = ref(false)
const searchOpen = ref(false)
const searchQuery = ref('')
const searchInput = ref(null)

const notificationMenuOpen = ref(false)
const notifications = ref([])
const unreadCount = ref(0)
const notificationsLoading = ref(false)
const notificationError = ref('')
const markingAllRead = ref(false)

let notificationInterval = null

const pages = [
  { name: 'Dashboard', path: '/', keywords: 'home overview' },
  { name: 'Employees', path: '/employees', keywords: 'staff team', adminOnly: true },
  { name: 'Payroll', path: '/payroll', keywords: 'salary payslip', adminOnly: true },
  {
    name: 'Accounting',
    path: '/accounting',
    keywords: 'profit loss cash flow tax receivable payable',
    adminOnly: true,
  },
  { name: 'Departments', path: '/departments', keywords: 'organization' },
  { name: 'Customers', path: '/customers', keywords: 'clients' },
  { name: 'Orders', path: '/orders', keywords: 'sales purchases' },
  { name: 'Reports', path: '/reports', keywords: 'analytics charts' },
  { name: 'Products', path: '/products', keywords: 'inventory items' },
  { name: 'Product Categories', path: '/product-categories', keywords: 'categories' },
  { name: 'Inventory', path: '/inventory', keywords: 'stock adjustments' },
  {
    name: 'Stock Reports',
    path: '/stock-reports',
    keywords: 'valuation movements reorder audit',
  },
  { name: 'Settings', path: '/settings', keywords: 'preferences' },
  { name: 'Users', path: '/users', keywords: 'accounts', adminOnly: true },
  {
    name: 'Activity Logs',
    path: '/activity-logs',
    keywords: 'history activities',
    adminOnly: true,
  },
]

const isAdmin = computed(() => user.value?.role?.toUpperCase() === 'ADMIN')

const availablePages = computed(() =>
  pages.filter((page) => !page.adminOnly || isAdmin.value),
)

const filteredPages = computed(() => {
  const query = searchQuery.value.trim().toLowerCase()

  if (!query) return availablePages.value.slice(0, 6)

  return availablePages.value.filter((page) =>
    `${page.name} ${page.keywords}`.toLowerCase().includes(query),
  )
})

const userInitials = computed(() => {
  const name = user.value?.fullName || 'User'

  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join('')
})

const userName = computed(() => user.value?.fullName || 'BusinessPulse User')
const userRole = computed(() => user.value?.role || 'USER')

const displayedNotifications = computed(() =>
  notifications.value.slice(0, 8),
)

function openSearch() {
  searchOpen.value = true
  profileMenuOpen.value = false
  notificationMenuOpen.value = false

  setTimeout(() => searchInput.value?.focus(), 0)
}

function closeSearch() {
  searchOpen.value = false
  searchQuery.value = ''
}

function navigateToPage(path) {
  closeSearch()
  profileMenuOpen.value = false
  notificationMenuOpen.value = false
  router.push(path)
}

function handleLogout() {
  logout()
  profileMenuOpen.value = false
  notificationMenuOpen.value = false
  router.push('/login')
}

// ---------------- NOTIFICATIONS ----------------


async function loadNotifications() {
  if (notificationsLoading.value) return

  notificationsLoading.value = true
  notificationError.value = ''

  try {
    const [allResponse, unreadResponse] = await Promise.all([
      api.get('/notifications'),
      api.get('/notifications/unread'),
    ])

    notifications.value = Array.isArray(allResponse.data)
      ? allResponse.data
      : []

    unreadCount.value = Array.isArray(unreadResponse.data)
      ? unreadResponse.data.length
      : 0
  } catch (error) {
    notificationError.value =
      error.response?.data?.message ||
      'Unable to load notifications.'
  } finally {
    notificationsLoading.value = false
  }
}


async function toggleNotificationMenu() {
  notificationMenuOpen.value = !notificationMenuOpen.value
  profileMenuOpen.value = false

  if (notificationMenuOpen.value) {
    await loadNotifications()
  }
}

async function markAsRead(notification) {
  if (notification.read) return

  try {
    await api.patch(`/notifications/${notification.id}/read`)

    notification.read = true
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  } catch (error) {
    console.error('Unable to mark notification as read:', error)
  }
}


async function markAllAsRead() {
  if (unreadCount.value === 0 || markingAllRead.value) return

  markingAllRead.value = true

  try {
    await api.patch('/notifications/read-all')

    notifications.value = notifications.value.map((notification) => ({
      ...notification,
      read: true,
    }))

    unreadCount.value = 0
    notificationError.value = ''
  } catch (error) {
    notificationError.value =
      error.response?.data?.message ||
      'Unable to mark notifications as read.'

    console.error('Mark all as read failed:', error)
  } finally {
    markingAllRead.value = false
  }
}


async function openNotification(notification) {
  await markAsRead(notification)

  notificationMenuOpen.value = false

  if (notification.type === 'ORDER') {
    router.push('/orders')
  } else if (notification.type === 'LOW_STOCK') {
    router.push('/inventory')
  }
}

function getNotificationIcon(type) {
  switch (type) {
    case 'LOW_STOCK':
      return AlertTriangle
    case 'ORDER':
      return ShoppingCart
    default:
      return Info
  }
}

function getNotificationClass(type) {
  switch (type) {
    case 'LOW_STOCK':
      return 'low-stock'
    case 'ORDER':
      return 'order'
    default:
      return 'general'
  }
}

function formatNotificationDate(date) {
  if (!date) return ''

  const parsedDate = new Date(date)

  if (Number.isNaN(parsedDate.getTime())) return ''

  return parsedDate.toLocaleString([], {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function handleKeydown(event) {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    openSearch()
  }

  if (event.key === 'Escape') {
    closeSearch()
    profileMenuOpen.value = false
    notificationMenuOpen.value = false
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)

  loadNotifications()

  notificationInterval = window.setInterval(() => {
    loadNotifications()
  }, 30000)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)

  if (notificationInterval) {
    window.clearInterval(notificationInterval)
  }
})
</script>

<template>
  <header class="top-header">
    <div class="header-left">
      <button
        class="mobile-menu"
        @click="$emit('toggle-sidebar')"
        aria-label="Open navigation"
      >
        <Menu :size="21" />
      </button>

      <button class="search-box" @click="openSearch">
        <Search :size="18" />
        <span>Search pages...</span>
        <kbd>Ctrl K</kbd>
      </button>
    </div>

    <div class="header-right">

      <!-- Notifications -->
      <div class="notification-container">
        <button
          class="notification-button"
          @click="toggleNotificationMenu"
          aria-label="Open notifications"
          :aria-expanded="notificationMenuOpen"
        >
          <Bell :size="20" />

          <span
            v-if="unreadCount > 0"
            class="notification-badge"
          >
            {{ unreadCount > 99 ? '99+' : unreadCount }}
          </span>
        </button>

        <div
          v-if="notificationMenuOpen"
          class="notification-dropdown"
        >
          <div class="notification-header">
            <div>
              <h3>Notifications</h3>
              <p>
                {{ unreadCount }} unread notification{{ unreadCount === 1 ? '' : 's' }}
              </p>
            </div>

            <button
              class="refresh-button"
              @click="loadNotifications"
              :disabled="notificationsLoading"
              aria-label="Refresh notifications"
              title="Refresh"
            >
              <RefreshCw
                :size="16"
                :class="{ spinning: notificationsLoading }"
              />
            </button>
          </div>

          <div class="notification-actions">
            <button
              @click="markAllAsRead"
              :disabled="unreadCount === 0 || markingAllRead"
            >
              <CheckCheck :size="15" />
              Mark all as read
            </button>
          </div>

          <div class="notification-list">

            <div v-if="notificationsLoading && notifications.length === 0" class="notification-state">
              <RefreshCw :size="20" class="spinning" />
              <span>Loading notifications...</span>
            </div>

            <div v-else-if="notificationError" class="notification-state error-state">
              {{ notificationError }}
              <button @click="loadNotifications">Try again</button>
            </div>

            <div
              v-else-if="displayedNotifications.length === 0"
              class="notification-state"
            >
              <Bell :size="25" />
              <strong>You're all caught up!</strong>
              <span>No notifications available.</span>
            </div>

            <button
              v-for="notification in displayedNotifications"
              :key="notification.id"
              class="notification-item"
              :class="{
                unread: !notification.read,
                [getNotificationClass(notification.type)]: true,
              }"
              @click="openNotification(notification)"
            >
              <div class="notification-icon">
                <component
                  :is="getNotificationIcon(notification.type)"
                  :size="18"
                />
              </div>

              <div class="notification-content">
                <div class="notification-title">
                  {{ notification.title }}
                  <span v-if="!notification.read" class="unread-dot"></span>
                </div>

                <p>{{ notification.message }}</p>

                <small>
                  {{ formatNotificationDate(notification.createdAt) }}
                </small>
              </div>

              <span
                v-if="!notification.read"
                class="mark-read-icon"
                title="Mark as read"
              >
                <Check :size="15" />
              </span>
            </button>
          </div>

          <div class="notification-footer">
            <span>Showing latest 8 notifications</span>
          </div>
        </div>
      </div>

      <!-- Profile -->
      <div class="profile-container">
        <button
          class="profile"
          @click="profileMenuOpen = !profileMenuOpen; notificationMenuOpen = false"
          aria-label="Open profile menu"
          :aria-expanded="profileMenuOpen"
        >
          <div class="profile-avatar">{{ userInitials }}</div>

          <div class="profile-info">
            <strong>{{ userName }}</strong>
            <small>{{ userRole }}</small>
          </div>

          <ChevronDown :size="16" />
        </button>

        <div v-if="profileMenuOpen" class="profile-dropdown">
          <div class="dropdown-user">
            <UserRound :size="18" />
            <div>
              <strong>{{ userName }}</strong>
              <small>{{ user?.email }}</small>
            </div>
          </div>

          <div class="dropdown-divider"></div>

          <button class="logout-button" @click="handleLogout">
            <LogOut :size="17" />
            <span>Logout</span>
          </button>
        </div>
      </div>
    </div>
  </header>

  <!-- Global Search -->
  <Teleport to="body">
    <div v-if="searchOpen" class="search-backdrop" @click.self="closeSearch">
      <section class="search-modal">
        <div class="search-modal-input">
          <Search :size="20" />

          <input
            ref="searchInput"
            v-model="searchQuery"
            placeholder="Search pages..."
            @keydown.enter="filteredPages.length && navigateToPage(filteredPages[0].path)"
          />

          <button @click="closeSearch" aria-label="Close search">
            <X :size="19" />
          </button>
        </div>

        <div class="search-results">
          <p class="search-label">
            {{ searchQuery ? 'SEARCH RESULTS' : 'QUICK NAVIGATION' }}
          </p>

          <button
            v-for="page in filteredPages"
            :key="page.path"
            class="search-result"
            @click="navigateToPage(page.path)"
          >
            <span>{{ page.name }}</span>
            <ArrowRight :size="16" />
          </button>

          <div v-if="filteredPages.length === 0" class="no-results">
            No pages found.
          </div>
        </div>

        <div class="search-footer">
          <span>ESC to close</span>
          <span>ENTER to open first result</span>
        </div>
      </section>
    </div>
  </Teleport>
</template>

<style scoped>
.top-header {
  height: 76px;
  background: white;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 32px;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.search-box {
  width: 320px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 13px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  color: #64748b;
  background: white;
  cursor: pointer;
  text-align: left;
}

.search-box span {
  flex: 1;
  font-size: 13px;
}

.search-box kbd {
  font-size: 10px;
  white-space: nowrap;
  background: #f1f5f9;
  padding: 4px 6px;
  border-radius: 4px;
  font-family: inherit;
}

.profile-container,
.notification-container {
  position: relative;
}

.profile {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #475569;
  background: transparent;
  border: none;
  cursor: pointer;
  text-align: left;
}

.profile-avatar {
  width: 37px;
  height: 37px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #dbeafe;
  color: #1d4ed8;
  font-weight: 700;
  font-size: 12px;
}

.profile-info strong,
.profile-info small {
  display: block;
}

.profile-info strong {
  font-size: 12px;
  color: #0f172a;
}

.profile-info small {
  font-size: 11px;
  margin-top: 3px;
  color: #64748b;
}

.profile-dropdown {
  position: absolute;
  top: calc(100% + 15px);
  right: 0;
  width: 245px;
  background: white;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.12);
  z-index: 50;
  padding: 10px;
}

.dropdown-user {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  color: #475569;
}

.dropdown-user div {
  min-width: 0;
}

.dropdown-user strong,
.dropdown-user small {
  display: block;
  overflow-wrap: anywhere;
}

.dropdown-user strong {
  color: #0f172a;
  font-size: 13px;
}

.dropdown-user small {
  color: #64748b;
  font-size: 11px;
  margin-top: 4px;
}

.dropdown-divider {
  height: 1px;
  background: #e5e7eb;
  margin: 8px 0;
}

.logout-button {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 10px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #dc2626;
  font-size: 13px;
  cursor: pointer;
  text-align: left;
}

.logout-button:hover {
  background: #fef2f2;
}

.mobile-menu {
  display: none;
  border: none;
  background: transparent;
  cursor: pointer;
}

/* Notification button */
.notification-button {
  width: 40px;
  height: 40px;
  position: relative;
  display: grid;
  place-items: center;
  border: 1px solid #e5e7eb;
  border-radius: 9px;
  background: white;
  color: #475569;
  cursor: pointer;
}

.notification-button:hover {
  background: #f8fafc;
  color: #2563eb;
}

.notification-badge {
  position: absolute;
  top: -6px;
  right: -6px;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  display: grid;
  place-items: center;
  border: 2px solid white;
  border-radius: 20px;
  background: #dc2626;
  color: white;
  font-size: 9px;
  font-weight: 700;
}

/* Notification dropdown */
.notification-dropdown {
  position: absolute;
  top: calc(100% + 14px);
  right: -70px;
  width: 370px;
  background: white;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  box-shadow: 0 15px 40px rgba(15, 23, 42, 0.15);
  z-index: 100;
  overflow: hidden;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #e5e7eb;
}

.notification-header h3 {
  margin: 0;
  font-size: 15px;
  color: #0f172a;
}

.notification-header p {
  margin: 5px 0 0;
  font-size: 11px;
  color: #64748b;
}

.refresh-button {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 7px;
  color: #64748b;
  cursor: pointer;
}

.refresh-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.notification-actions {
  display: flex;
  justify-content: flex-end;
  padding: 9px 13px;
  border-bottom: 1px solid #f1f5f9;
}

.notification-actions button {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  background: transparent;
  border: none;
  color: #2563eb;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
}

.notification-actions button:disabled {
  color: #94a3b8;
  cursor: not-allowed;
}

.notification-list {
  max-height: 380px;
  overflow-y: auto;
}

.notification-item {
  width: 100%;
  display: flex;
  align-items: flex-start;
  gap: 11px;
  padding: 14px;
  text-align: left;
  border: none;
  border-bottom: 1px solid #f1f5f9;
  background: white;
  cursor: pointer;
}

.notification-item:hover {
  background: #f8fafc;
}

.notification-item.unread {
  background: #f8fbff;
}

.notification-icon {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: 9px;
}

.notification-item.low-stock .notification-icon {
  color: #d97706;
  background: #fef3c7;
}

.notification-item.order .notification-icon {
  color: #2563eb;
  background: #dbeafe;
}

.notification-item.general .notification-icon {
  color: #64748b;
  background: #f1f5f9;
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-title {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #0f172a;
  font-size: 12px;
  font-weight: 700;
}

.notification-content p {
  margin: 5px 0;
  color: #475569;
  font-size: 11px;
  line-height: 1.5;
}

.notification-content small {
  color: #94a3b8;
  font-size: 10px;
}

.unread-dot {
  width: 7px;
  height: 7px;
  flex-shrink: 0;
  border-radius: 50%;
  background: #2563eb;
}

.mark-read-icon {
  color: #2563eb;
  margin-top: 3px;
}

.notification-state {
  min-height: 150px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 9px;
  padding: 20px;
  color: #94a3b8;
  font-size: 12px;
  text-align: center;
}

.notification-state strong {
  color: #334155;
  font-size: 13px;
}

.error-state {
  color: #dc2626;
}

.error-state button {
  border: none;
  background: transparent;
  color: #2563eb;
  cursor: pointer;
}

.notification-footer {
  padding: 10px;
  text-align: center;
  background: #f8fafc;
  border-top: 1px solid #e5e7eb;
  color: #94a3b8;
  font-size: 10px;
}

.spinning {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

/* Search modal */
.search-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(15, 23, 42, 0.45);
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding: 15vh 16px 20px;
}

.search-modal {
  width: 100%;
  max-width: 540px;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 13px;
  box-shadow: 0 25px 70px rgba(0, 0, 0, 0.2);
  overflow: hidden;
}

.search-modal-input {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 17px;
  color: #64748b;
  border-bottom: 1px solid #e5e7eb;
}

.search-modal-input input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  font: inherit;
  font-size: 14px;
}

.search-modal-input button {
  border: none;
  background: transparent;
  color: #64748b;
  cursor: pointer;
}

.search-results {
  padding: 12px;
  max-height: 350px;
  overflow-y: auto;
}

.search-label {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #94a3b8;
  padding: 0 9px;
}

.search-result {
  width: 100%;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 10px;
  border: none;
  border-radius: 7px;
  background: white;
  color: #334155;
  cursor: pointer;
  text-align: left;
  font-size: 13px;
}

.search-result:hover {
  background: #f1f5f9;
  color: #1d4ed8;
}

.no-results {
  padding: 25px 10px;
  text-align: center;
  color: #64748b;
  font-size: 13px;
}

.search-footer {
  display: flex;
  justify-content: space-between;
  padding: 12px 16px;
  background: #f8fafc;
  border-top: 1px solid #e5e7eb;
  color: #94a3b8;
  font-size: 10px;
}

@media (max-width: 768px) {
  .top-header {
    padding: 0 15px;
  }

  .mobile-menu {
    display: block;
  }

  .search-box {
    width: 190px;
  }

  .profile-info,
  .profile > svg {
    display: none;
  }

  .notification-dropdown {
    right: -55px;
  }
}

@media (max-width: 480px) {
  .search-box {
    width: 145px;
  }

  .header-left,
  .header-right {
    gap: 10px;
  }

  .search-footer {
    gap: 10px;
  }

  .notification-dropdown {
    position: fixed;
    top: 85px;
    left: 10px;
    right: 10px;
    width: auto;
  }
}
</style>
