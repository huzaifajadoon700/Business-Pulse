<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'

import AppSidebar from '../components/layout/AppSidebar.vue'
import AppHeader from '../components/layout/AppHeader.vue'

const route = useRoute()
const mobileSidebarOpen = ref(false)

watch(
  () => route.path,
  () => {
    mobileSidebarOpen.value = false
  },
)
</script>

<template>
  <div class="app-layout">
    <div class="sidebar-wrapper" :class="{ 'mobile-open': mobileSidebarOpen }">
      <AppSidebar />
    </div>

    <button
      v-if="mobileSidebarOpen"
      class="sidebar-overlay"
      @click="mobileSidebarOpen = false"
      aria-label="Close navigation"
    ></button>

    <div class="main-area">
      <AppHeader @toggle-sidebar="mobileSidebarOpen = !mobileSidebarOpen" />

      <main class="page-content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style>
.app-layout {
  min-height: 100vh;
  display: flex;
  background: #f8fafc;
}

.main-area {
  flex: 1;
  min-width: 0;
}

.page-content {
  padding: 32px;
  min-height: calc(100vh - 76px);
}

.sidebar-overlay {
  display: none;
}

@media (max-width: 768px) {
  .page-content {
    padding: 20px 15px;
  }

  .sidebar-wrapper {
    display: none;
  }

  .sidebar-wrapper.mobile-open {
    display: block;
    position: fixed;
    z-index: 20;
    inset: 0 auto 0 0;
  }

  .sidebar-wrapper.mobile-open .sidebar {
    display: flex !important;
    height: 100vh;
  }

  .sidebar-overlay {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 10;
    width: 100%;
    height: 100%;
    border: none;
    background: rgba(15, 23, 42, 0.5);
  }
}
</style>
