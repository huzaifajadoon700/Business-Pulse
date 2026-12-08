<script setup>
import { Search, Bell, ChevronDown, Menu } from 'lucide-vue-next'

defineEmits(['toggle-sidebar'])
</script>

<template>
  <header class="top-header">
    <div class="header-left">
      <button class="mobile-menu" @click="$emit('toggle-sidebar')">
        <Menu :size="21" />
      </button>

      <div class="search-box">
        <Search :size="18" />
        <input type="text" placeholder="Search anything..." />
        <span>Ctrl K</span>
      </div>
    </div>

    <div class="header-right">
      <button class="icon-button">
        <Bell :size="20" />
        <span class="notification-dot"></span>
      </button>

      <div class="profile">
        <div class="profile-avatar">HJ</div>

        <div class="profile-info">
          <strong>Administrator</strong>
          <small>Admin</small>
        </div>

        <ChevronDown :size="16" />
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

.profile {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #475569;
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
</style>
