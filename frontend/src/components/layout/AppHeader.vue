<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, ChevronDown, Menu, LogOut, UserRound, X, ArrowRight } from 'lucide-vue-next'

import { useAuth } from '../../stores/auth'

defineEmits(['toggle-sidebar'])

const router = useRouter()
const { user, logout } = useAuth()

const profileMenuOpen = ref(false)
const searchOpen = ref(false)
const searchQuery = ref('')
const searchInput = ref(null)

const pages = [
  { name: 'Dashboard', path: '/', keywords: 'home overview' },
  { name: 'Employees', path: '/employees', keywords: 'staff team' },
  { name: 'Departments', path: '/departments', keywords: 'organization' },
  { name: 'Customers', path: '/customers', keywords: 'clients' },
  { name: 'Orders', path: '/orders', keywords: 'sales purchases' },
  { name: 'Reports', path: '/reports', keywords: 'analytics charts' },
  { name: 'Products', path: '/products', keywords: 'inventory items' },
  { name: 'Product Categories', path: '/product-categories', keywords: 'categories' },
  { name: 'Inventory', path: '/inventory', keywords: 'stock adjustments' },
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

const availablePages = computed(() => pages.filter((page) => !page.adminOnly || isAdmin.value))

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

function openSearch() {
  searchOpen.value = true
  profileMenuOpen.value = false

  setTimeout(() => searchInput.value?.focus(), 0)
}

function closeSearch() {
  searchOpen.value = false
  searchQuery.value = ''
}

function navigateToPage(path) {
  closeSearch()
  profileMenuOpen.value = false
  router.push(path)
}

function handleLogout() {
  logout()
  profileMenuOpen.value = false
  router.push('/login')
}

function handleKeydown(event) {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    openSearch()
  }

  if (event.key === 'Escape') {
    closeSearch()
    profileMenuOpen.value = false
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<template>
  <header class="top-header">
    <div class="header-left">
      <button class="mobile-menu" @click="$emit('toggle-sidebar')" aria-label="Open navigation">
        <Menu :size="21" />
      </button>

      <button class="search-box" @click="openSearch">
        <Search :size="18" />
        <span>Search pages...</span>
        <kbd>Ctrl K</kbd>
      </button>
    </div>

    <div class="header-right">
      <div class="profile-container">
        <button
          class="profile"
          @click="profileMenuOpen = !profileMenuOpen"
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

          <div v-if="filteredPages.length === 0" class="no-results">No pages found.</div>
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

.profile-container {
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
}
</style>
