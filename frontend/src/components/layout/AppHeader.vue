<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'

import { Search, Bell, ChevronDown, Menu, LogOut, UserRound } from 'lucide-vue-next'

import { useAuth } from '../../stores/auth'

defineEmits(['toggle-sidebar'])

const router = useRouter()

const { user, logout } = useAuth()

const profileMenuOpen = ref(false)

const userInitials = computed(() => {
  const name = user.value?.fullName || 'User'

  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join('')
})

const userName = computed(() => {
  return user.value?.fullName || 'BusinessPulse User'
})

const userRole = computed(() => {
  return user.value?.role || 'USER'
})

function handleLogout() {
  logout()
  profileMenuOpen.value = false
  router.push('/login')
}
</script>

<template>
  <header class="top-header">
    <div class="header-left">
      <button class="mobile-menu" @click="$emit('toggle-sidebar')" aria-label="Open navigation">
        <Menu :size="21" />
      </button>

      <div class="search-box">
        <Search :size="18" />

        <input type="text" placeholder="Search anything..." />

        <span>Ctrl K</span>
      </div>
    </div>

    <div class="header-right">
      <button class="icon-button" aria-label="Notifications">
        <Bell :size="20" />
        <span class="notification-dot"></span>
      </button>

      <div class="profile-container">
        <button
          class="profile"
          @click="profileMenuOpen = !profileMenuOpen"
          aria-label="Open profile menu"
          :aria-expanded="profileMenuOpen"
        >
          <div class="profile-avatar">
            {{ userInitials }}
          </div>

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
}

.search-box input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  font-size: 13px;
}

.search-box span {
  font-size: 10px;
  white-space: nowrap;
  background: #f1f5f9;
  padding: 4px 6px;
  border-radius: 4px;
}

.icon-button {
  position: relative;
  border: none;
  background: transparent;
  color: #475569;
  cursor: pointer;
}

.notification-dot {
  position: absolute;
  width: 7px;
  height: 7px;
  background: #ef4444;
  border-radius: 50%;
  right: 0;
  top: 0;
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
}
</style>
