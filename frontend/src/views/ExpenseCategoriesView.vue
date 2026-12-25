
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  Plus,
  Search,
  RefreshCw,
  Pencil,
  Power,
  X,
  Tags,
  AlertCircle,
} from 'lucide-vue-next'

import expenseCategoryService from '../services/expenseCategoryService'

const categories = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const search = ref('')

const showModal = ref(false)
const editingId = ref(null)

const form = ref({
  name: '',
  description: '',
})

const filteredCategories = computed(() => {
  const keyword = search.value.trim().toLowerCase()

  if (!keyword) return categories.value

  return categories.value.filter((category) =>
    [category.name, category.description]
      .some((value) => value?.toLowerCase().includes(keyword))
  )
})

const activeCount = computed(() =>
  categories.value.filter((item) => item.active).length
)

const inactiveCount = computed(() =>
  categories.value.filter((item) => !item.active).length
)

async function fetchCategories() {
  loading.value = true
  error.value = ''

  try {
    const response = await expenseCategoryService.getAll()
    categories.value = response.data || []
  } catch (err) {
    console.error(err)
    error.value =
      err.response?.data?.message || 'Unable to load expense categories.'
  } finally {
    loading.value = false
  }
}

function openAddModal() {
  editingId.value = null
  form.value = { name: '', description: '' }
  error.value = ''
  showModal.value = true
}

function openEditModal(category) {
  editingId.value = category.id
  form.value = {
    name: category.name || '',
    description: category.description || '',
  }
  error.value = ''
  showModal.value = true
}

function closeModal() {
  showModal.value = false
  editingId.value = null
  form.value = { name: '', description: '' }
}

async function saveCategory() {
  if (!form.value.name.trim()) {
    error.value = 'Category name is required.'
    return
  }

  saving.value = true
  error.value = ''

  const payload = {
    name: form.value.name.trim(),
    description: form.value.description.trim(),
  }

  try {
    if (editingId.value) {
      await expenseCategoryService.update(editingId.value, payload)
    } else {
      await expenseCategoryService.create(payload)
    }

    closeModal()
    await fetchCategories()
  } catch (err) {
    console.error(err)
    error.value =
      err.response?.data?.message || 'Unable to save category.'
  } finally {
    saving.value = false
  }
}

async function toggleCategory(category) {
  const action = category.active
    ? expenseCategoryService.deactivate
    : expenseCategoryService.activate

  const confirmed = window.confirm(
    `${category.active ? 'Deactivate' : 'Activate'} "${category.name}"?`
  )

  if (!confirmed) return

  error.value = ''

  try {
    await action(category.id)
    await fetchCategories()
  } catch (err) {
    console.error(err)
    error.value =
      err.response?.data?.message || 'Unable to update category status.'
  }
}

onMounted(fetchCategories)

const paging = useTable(filteredCategories, {
  name: 'name',
  description: 'description',
  status: (row) => (row.active ? 'Active' : 'Inactive'),
  created: 'createdAt',
})
</script>

<template>
  <div class="expense-categories-page">
    <div class="page-header">
      <div>
        <h1>Expense Categories</h1>
        <p>Organize and manage your business expense categories.</p>
      </div>

      <button class="primary-btn" @click="openAddModal">
        <Plus :size="17" />
        Add Category
      </button>
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon total"><Tags :size="21" /></div>
        <div>
          <span>Total Categories</span>
          <strong>{{ categories.length }}</strong>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon active"><Power :size="21" /></div>
        <div>
          <span>Active Categories</span>
          <strong>{{ activeCount }}</strong>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon inactive"><AlertCircle :size="21" /></div>
        <div>
          <span>Inactive Categories</span>
          <strong>{{ inactiveCount }}</strong>
        </div>
      </div>
    </div>

    <div v-if="error && !showModal" class="error-message">
      <AlertCircle :size="17" />
      {{ error }}
    </div>

    <div class="content-card">
      <div class="table-toolbar">
        <div>
          <h2>All Categories</h2>
          <p>Manage expense classification.</p>
        </div>

        <div class="toolbar-actions">
          <div class="search-box">
            <Search :size="17" />
            <input
              v-model="search"
              placeholder="Search categories..."
            />
          </div>

          <button
            class="icon-btn"
            title="Refresh"
            @click="fetchCategories"
          >
            <RefreshCw :size="17" />
          </button>
        </div>
      </div>

      <div v-if="loading" class="loading-state">
        Loading categories...
      </div>

      <div v-else-if="filteredCategories.length === 0" class="empty-state">
        <Tags :size="36" />
        <h3>No categories found</h3>
        <p>Try another search or add a new expense category.</p>
      </div>

      <div v-else class="table-scroll">
        <table>
          <thead>
            <tr>
              <SortHeader :table="paging" column="name">CATEGORY</SortHeader>
              <SortHeader :table="paging" column="description">DESCRIPTION</SortHeader>
              <SortHeader :table="paging" column="status">STATUS</SortHeader>
              <SortHeader :table="paging" column="created">CREATED</SortHeader>
              <th>ACTIONS</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="category in paging.rows" :key="category.id">
              <td>
                <div class="category-name">
                  <div class="category-avatar">
                    {{ category.name?.charAt(0).toUpperCase() }}
                  </div>
                  <strong>{{ category.name }}</strong>
                </div>
              </td>

              <td class="description-cell">
                {{ category.description || '—' }}
              </td>

              <td>
                <span
                  class="status-badge"
                  :class="category.active ? 'status-active' : 'status-inactive'"
                >
                  {{ category.active ? 'Active' : 'Inactive' }}
                </span>
              </td>

              <td>
                {{ category.createdAt
                  ? new Date(category.createdAt).toLocaleDateString('en-PK')
                  : '—'
                }}
              </td>

              <td>
                <div class="row-actions">
                  <button
                    class="edit-btn"
                    title="Edit category"
                    @click="openEditModal(category)"
                  >
                    <Pencil :size="16" />
                  </button>

                  <button
                    :class="category.active ? 'deactivate-btn' : 'activate-btn'"
                    :title="category.active ? 'Deactivate' : 'Activate'"
                    @click="toggleCategory(category)"
                  >
                    <Power :size="16" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <TablePager :table="paging" />
    </div>

    <div v-if="showModal" class="modal-overlay" @click.self="closeModal">
      <div class="modal">
        <div class="modal-header">
          <div>
            <h2>{{ editingId ? 'Edit Category' : 'Add Expense Category' }}</h2>
            <p>Enter the category information below.</p>
          </div>

          <button class="close-btn" @click="closeModal">
            <X :size="20" />
          </button>
        </div>

        <form @submit.prevent="saveCategory">
          <div class="form-group">
            <label>Category Name</label>
            <input
              v-model="form.name"
              type="text"
              maxlength="100"
              placeholder="e.g. Office Rent"
              required
            />
          </div>

          <div class="form-group">
            <label>Description</label>
            <textarea
              v-model="form.description"
              rows="4"
              maxlength="500"
              placeholder="Describe this expense category..."
            />
          </div>

          <div v-if="error" class="error-message">
            <AlertCircle :size="16" />
            {{ error }}
          </div>

          <div class="modal-actions">
            <button type="button" class="cancel-btn" @click="closeModal">
              Cancel
            </button>

            <button type="submit" class="primary-btn" :disabled="saving">
              {{ saving ? 'Saving...' : editingId ? 'Save Changes' : 'Create Category' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.expense-categories-page { color: #0f172a; }
.page-header, .table-toolbar, .toolbar-actions, .category-name, .row-actions {
  display: flex; align-items: center; justify-content: space-between; gap: 14px;
}
.page-header { margin-bottom: 25px; }
.page-header h1 { margin: 0; font-size: 25px; font-weight: 750; }
.page-header p, .table-toolbar p { color: #64748b; margin: 7px 0 0; font-size: 13px; }
.primary-btn, .cancel-btn, .icon-btn, .edit-btn, .activate-btn, .deactivate-btn, .close-btn {
  border: 0; border-radius: 9px; cursor: pointer; display: inline-flex;
  align-items: center; justify-content: center; gap: 8px; font-weight: 600;
}
.primary-btn { background: #2563eb; color: white; padding: 11px 16px; }
.primary-btn:disabled { opacity: .6; cursor: not-allowed; }
.stats-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 22px; }
.stat-card { background: white; border: 1px solid #e8edf4; border-radius: 13px; padding: 19px; display: flex; align-items: center; gap: 14px; }
.stat-card span { display: block; color: #64748b; font-size: 12px; margin-bottom: 5px; }
.stat-card strong { font-size: 23px; }
.stat-icon { width: 43px; height: 43px; border-radius: 11px; display: grid; place-items: center; }
.stat-icon.total { color: #2563eb; background: #eff6ff; }
.stat-icon.active { color: #059669; background: #ecfdf5; }
.stat-icon.inactive { color: #d97706; background: #fffbeb; }
.content-card { background: white; border: 1px solid #e8edf4; border-radius: 13px; overflow: hidden; }
.table-toolbar { padding: 20px; }
.table-toolbar h2 { margin: 0; font-size: 16px; }
.search-box { display: flex; align-items: center; gap: 8px; border: 1px solid #e2e8f0; border-radius: 9px; padding: 9px 11px; color: #64748b; }
.search-box input { border: 0; outline: 0; width: 190px; color: #0f172a; }
.icon-btn { width: 38px; height: 38px; background: #f1f5f9; color: #475569; }
.table-scroll { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; white-space: nowrap; }
th { background: #f8fafc; color: #64748b; font-size: 10px; letter-spacing: .06em; text-align: left; padding: 13px 18px; }
td { border-top: 1px solid #eef2f7; padding: 14px 18px; font-size: 13px; }
.category-name { justify-content: flex-start; }
.category-avatar { width: 34px; height: 34px; border-radius: 9px; display: grid; place-items: center; background: #eff6ff; color: #2563eb; font-weight: 700; }
.description-cell { color: #64748b; max-width: 280px; overflow: hidden; text-overflow: ellipsis; }
.status-badge { padding: 5px 9px; border-radius: 20px; font-size: 11px; font-weight: 650; }
.status-active { color: #047857; background: #ecfdf5; }
.status-inactive { color: #b45309; background: #fffbeb; }
.row-actions { justify-content: flex-start; }
.edit-btn, .activate-btn, .deactivate-btn { width: 32px; height: 32px; background: #f1f5f9; color: #475569; }
.activate-btn { color: #059669; background: #ecfdf5; }
.deactivate-btn { color: #dc2626; background: #fef2f2; }
.loading-state, .empty-state { padding: 48px 20px; text-align: center; color: #64748b; }
.empty-state h3 { color: #0f172a; margin-bottom: 5px; }
.empty-state p { font-size: 13px; }
.error-message { display: flex; align-items: center; gap: 8px; color: #b91c1c; background: #fef2f2; border-radius: 8px; padding: 10px 12px; margin: 12px 20px; font-size: 13px; }
.modal-overlay { position: fixed; inset: 0; background: #0f172a80; display: grid; place-items: center; padding: 18px; z-index: 1000; }
.modal { width: 100%; max-width: 480px; background: white; border-radius: 15px; padding: 23px; box-shadow: 0 20px 60px #0f172a30; }
.modal-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 22px; }
.modal-header h2 { margin: 0; font-size: 19px; }
.modal-header p { margin: 6px 0 0; color: #64748b; font-size: 12px; }
.close-btn { width: 34px; height: 34px; background: #f1f5f9; color: #475569; }
.form-group { display: flex; flex-direction: column; gap: 7px; margin-bottom: 17px; }
.form-group label { font-size: 12px; font-weight: 650; color: #334155; }
.form-group input, .form-group textarea { width: 100%; box-sizing: border-box; border: 1px solid #dbe3ed; border-radius: 8px; padding: 11px 12px; outline: none; font: inherit; font-size: 13px; }
.form-group input:focus, .form-group textarea:focus { border-color: #2563eb; }
.form-group textarea { resize: vertical; }
.modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 22px; }
.cancel-btn { padding: 10px 15px; color: #475569; background: #f1f5f9; }
.modal .error-message { margin: 0; }
@media (max-width: 700px) {
  .stats-grid { grid-template-columns: 1fr; }
  .page-header, .table-toolbar { align-items: flex-start; flex-direction: column; }
  .toolbar-actions, .search-box { width: 100%; }
  .search-box input { width: 100%; }
}
</style>
