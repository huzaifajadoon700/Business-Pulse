import { createRouter, createWebHistory } from 'vue-router'

import AppLayout from '../layouts/AppLayout.vue'
import DashboardView from '../views/DashboardView.vue'
import EmployeesView from '../views/EmployeesView.vue'

import { requireAuth, guestOnly, requireAdmin } from './authGuard'
import ActivityLogsView from '../views/ActivityLogsView.vue'
import ProductsView from '../views/ProductsView.vue'

const DepartmentsView = () => import('../views/DepartmentsView.vue')
const ProductCategoriesView = () => import('../views/ProductCategoriesView.vue')
const InventoryView = () => import('../views/InventoryView.vue')
const SuppliersView = () => import('../views/SuppliersView.vue')
const PurchasesView = () => import('../views/PurchasesView.vue')
const InvoicesView = () => import('../views/InvoicesView.vue')

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),

  routes: [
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
          beforeEnter: requireAdmin,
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
          path: 'invoices',
          name: 'invoices',
          component: InvoicesView,
        },
        {
          path: 'payroll',
          name: 'payroll',
          component: () => import('../views/PayrollView.vue'),
          beforeEnter: requireAdmin,
        },
        {
          path: 'accounting',
          name: 'accounting',
          component: () => import('../views/AccountingView.vue'),
          beforeEnter: requireAdmin,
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
        {
          path: 'product-categories',
          name: 'ProductCategories',
          component: ProductCategoriesView,
        },
        {
          path: 'inventory',
          name: 'Inventory',
          component: InventoryView,
        },
        {
          path: 'stock-reports',
          name: 'StockReports',
          component: () => import('../views/StockReportsView.vue'),
        },
        {
          path: 'suppliers',
          name: 'Suppliers',
          component: SuppliersView,
        },
        {
          path: 'purchases',
          name: 'Purchases',
          component: PurchasesView,
        },
        {
          path: 'expense-categories',
          name: 'ExpenseCategories',
          component: () => import('../views/ExpenseCategoriesView.vue'),
        },
        {
          path: 'expenses',
          name: 'Expenses',
          component: () => import('../views/ExpensesView.vue'),
        },
      ],
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

export default router
