import { createRouter, createWebHistory } from 'vue-router'

import AppLayout from '../layouts/AppLayout.vue'
import DashboardView from '../views/DashboardView.vue'
import EmployeesView from '../views/EmployeesView.vue'

import { requireAuth, guestOnly, requireAdmin } from './authGuard'
import ActivityLogsView from '../views/ActivityLogsView.vue'
import ProductsView from '../views/ProductsView.vue'

const DepartmentsView = () => import('../views/DepartmentsView.vue')

const PlaceholderView = {
  template: `
        <div style="padding: 10px 0">
            <h1 style="color: #0f172a; font-size: 25px">
                {{ $route.meta.title }}
            </h1>

            <p style="color: #64748b; margin-top: 10px">
                This module is coming soon.
            </p>
        </div>
    `,
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),

  routes: [
    // Public authentication routes
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      beforeEnter: guestOnly,
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
      beforeEnter: guestOnly,
    },

    // Protected dashboard routes
    {
      path: '/',
      component: AppLayout,
      beforeEnter: requireAuth,

      children: [
        {
          path: '',
          name: 'dashboard',
          component: DashboardView,
        },
        {
          path: 'employees',
          name: 'employees',
          component: EmployeesView,
        },
        {
          path: 'departments',
          name: 'departments',
          component: DepartmentsView,
        },
        {
          path: 'customers',
          name: 'customers',
          component: () => import('../views/CustomersView.vue'),
        },
        {
          path: 'orders',
          name: 'orders',
          component: () => import('../views/OrdersView.vue'),
        },
        {
          path: 'reports',
          name: 'reports',
          component: () => import('../views/ReportsView.vue'),
        },
        {
          path: 'settings',
          name: 'settings',
          component: () => import('../views/SettingsView.vue'),
          meta: { title: 'Settings' },
        },
        {
          path: 'users',
          name: 'users',
          component: () => import('../views/UsersView.vue'),
          beforeEnter: requireAdmin,
        },
        {
          path: 'activity-logs',
          name: 'ActivityLogs',
          component: ActivityLogsView,
          beforeEnter: requireAdmin,
        },
        {
          path: 'products',
          name: 'Products',
          component: ProductsView,
        },
      ],
    },

    // Redirect unknown routes
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

export default router
