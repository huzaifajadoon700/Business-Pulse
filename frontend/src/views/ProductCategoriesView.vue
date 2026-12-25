
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
  Tags, Plus, Pencil, Trash2, RefreshCw, X,
  AlertTriangle, Search, CheckCircle, Ban,
} from 'lucide-vue-next'
import productCategoryService from '../services/productCategoryService'
import { useAuth } from '../stores/auth'

const { isAdmin } = useAuth()

const categories = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const search = ref('')
const showForm = ref(false)
const editingId = ref(null)

const emptyForm = () => ({
  name: '',
  description: '',
  active: true,
})

const form = ref(emptyForm())

const filteredCategories = computed(() => {
  const query = search.value.trim().toLowerCase()

  if (!query) return categories.value

  return categories.value.filter(category =>
    category.name?.toLowerCase().includes(query) ||
    category.description?.toLowerCase().includes(query)
  )
})

const activeCount = computed(() =>
  categories.value.filter(category => category.active).length
)

async function fetchCategories() {
  loading.value = true
  error.value = ''

  try {
    const response = await productCategoryService.getAll()
    categories.value = response.data
  } catch (err) {
    error.value =
      err.response?.data?.message || 'Unable to load categories.'
  } finally {
    loading.value = false
  }
}

function openAddForm() {
  editingId.value = null
  form.value = emptyForm()
  error.value = ''
  showForm.value = true
}

function openEditForm(category) {
  editingId.value = category.id
  form.value = {
    name: category.name,
    description: category.description || '',
    active: category.active,
  }
  error.value = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
  editingId.value = null
  form.value = emptyForm()
}

async function saveCategory() {
  error.value = ''

  if (!form.value.name.trim()) {
    error.value = 'Category name is required.'
    return
  }

  saving.value = true

  const payload = {
    name: form.value.name.trim(),
    description: form.value.description.trim(),
    active: form.value.active,
  }

  try {
    if (editingId.value) {
      await productCategoryService.update(editingId.value, payload)
    } else {
      await productCategoryService.create(payload)
    }

    closeForm()
    await fetchCategories()
  } catch (err) {
    error.value =
      err.response?.data?.message || 'Unable to save category.'
  } finally {
    saving.value = false
  }
}

async function toggleStatus(category) {
  const action = category.active ? 'deactivate' : 'activate'

  if (!window.confirm(`Are you sure you want to ${action} "${category.name}"?`)) {
    return
  }

  error.value = ''

  try {
    await productCategoryService.update(category.id, {
      name: category.name,
      description: category.description || '',
      active: !category.active,
    })

    await fetchCategories()
  } catch (err) {
    error.value =
      err.response?.data?.message || 'Unable to update category status.'
  }
}

async function deleteCategory(category) {
  if (!window.confirm(
    `Delete "${category.name}"? This is only possible when no products use this category.`
  )) {
    return
  }

  error.value = ''

  try {
    await productCategoryService.delete(category.id)
    await fetchCategories()
  } catch (err) {
    error.value =
      err.response?.data?.message || 'Unable to delete category.'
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
  <div class="categories-page">
    <div class="page-header">
      <div class="page-title">
        <div class="title-icon"><Tags :size="23" /></div>
        <div>
          <h1>Product Categories</h1>
          <p>Organize and manage your product categories.</p>
        </div>
      </div>

      <div class="header-actions">
        <button class="btn-secondary" @click="fetchCategories">
          <RefreshCw :size="16" /> Refresh
        </button>
        <button class="btn-primary" @click="openAddForm">
          <Plus :size="17" /> Add Category
        </button>
      </div>
    </div>

    <div v-if="error && !showForm" class="error-banner">
      <AlertTriangle :size="17" /> {{ error }}
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon purple"><Tags :size="21" /></div>
        <div><p>Total Categories</p><h2>{{ categories.length }}</h2></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><CheckCircle :size="21" /></div>
        <div><p>Active Categories</p><h2>{{ activeCount }}</h2></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><Ban :size="21" /></div>
        <div><p>Inactive Categories</p><h2>{{ categories.length - activeCount }}</h2></div>
      </div>
    </div>

    <div class="content-card">
      <div class="table-header">
        <div>
          <h2>All Categories</h2>
          <p>Manage category names and availability.</p>
        </div>
        <div class="search-box">
          <Search :size="17" />
          <input v-model="search" placeholder="Search categories..." />
        </div>
      </div>

      <div v-if="loading" class="state-message">
        <RefreshCw class="spin" :size="22" />
        Loading categories...
      </div>

      <div v-else-if="filteredCategories.length === 0" class="state-message">
        <Tags :size="35" />
        <h3>No categories found</h3>
        <p>Create a category to organize your products.</p>
      </div>

      <div v-else class="table-wrapper">
        <table>
          <thead>
            <tr>
              <SortHeader :table="paging" column="name">Category</SortHeader>
              <SortHeader :table="paging" column="description">Description</SortHeader>
              <SortHeader :table="paging" column="status">Status</SortHeader>
              <SortHeader :table="paging" column="created">Created</SortHeader>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="category in paging.rows" :key="category.id">
              <td>
                <strong>{{ category.name }}</strong>
                <small class="subtext">#{{ category.id }}</small>
              </td>
              <td>{{ category.description || '—' }}</td>
              <td>
                <span class="status" :class="category.active ? 'active' : 'inactive'">
                  {{ category.active ? 'Active' : 'Inactive' }}
                </span>
              </td>
              <td>{{ category.createdAt ? new Date(category.createdAt).toLocaleDateString() : '—' }}</td>
              <td>
                <div class="actions">
                  <button class="action-btn edit" title="Edit" @click="openEditForm(category)">
                    <Pencil :size="16" />
                  </button>
                  <button
                    class="action-btn toggle"
                    :title="category.active ? 'Deactivate' : 'Activate'"
                    @click="toggleStatus(category)"
                  >
                    <Ban v-if="category.active" :size="16" />
                    <CheckCircle v-else :size="16" />
                  </button>
                  <button v-if="isAdmin" class="action-btn delete" title="Delete" @click="deleteCategory(category)">
                    <Trash2 :size="16" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <TablePager :table="paging" />

      <div class="table-footer">
        {{ filteredCategories.length }} of {{ categories.length }} categories match
      </div>
    </div>

    <div v-if="showForm" class="modal-overlay" @click.self="closeForm">
      <div class="modal-card">
        <div class="modal-header">
          <div>
            <h2>{{ editingId ? 'Edit Category' : 'Add Category' }}</h2>
            <p>Enter category details below.</p>
          </div>
          <button class="close-btn" @click="closeForm"><X :size="20" /></button>
        </div>

        <form @submit.prevent="saveCategory">
          <div v-if="error" class="form-error">{{ error }}</div>

          <div class="form-group">
            <label>Category Name *</label>
            <input v-model="form.name" maxlength="100" required placeholder="Electronics" />
          </div>

          <div class="form-group">
            <label>Description</label>
            <textarea v-model="form.description" maxlength="500" rows="4"
              placeholder="Describe this category..." />
          </div>

          <label class="checkbox-label">
            <input v-model="form.active" type="checkbox" />
            Category is active
          </label>

          <div class="modal-actions">
            <button type="button" class="btn-secondary" @click="closeForm">Cancel</button>
            <button type="submit" class="btn-primary" :disabled="saving">
              {{ saving ? 'Saving...' : editingId ? 'Update Category' : 'Save Category' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.categories-page { padding: 4px 0 24px; color: var(--text-primary, #172033); }
.page-header, .page-title, .header-actions, .actions { display: flex; align-items: center; gap: 12px; }
.page-header { justify-content: space-between; margin-bottom: 25px; }
.title-icon, .stat-icon { display: grid; place-items: center; border-radius: 11px; }
.title-icon { width: 48px; height: 48px; background: #eef2ff; color: #4f46e5; }
.page-header h1 { margin: 0 0 5px; font-size: 25px; }
.page-header p, .table-header p { margin: 0; color: var(--text-secondary, #8490a4); font-size: 13px; }
.btn-primary, .btn-secondary { display: inline-flex; align-items: center; justify-content: center; gap: 8px; padding: 10px 15px; border-radius: 9px; font-size: 13px; font-weight: 600; cursor: pointer; border: 1px solid transparent; }
.btn-primary { color: white; background: #4f46e5; }
.btn-primary:disabled { opacity: .6; cursor: not-allowed; }
.btn-secondary { color: var(--text-primary, #344054); background: var(--surface, white); border-color: var(--border, #e5e7eb); }
.stats-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; margin-bottom: 22px; }
.stat-card { display: flex; align-items: center; gap: 14px; padding: 20px; background: var(--surface, white); border: 1px solid var(--border, #edf0f5); border-radius: 13px; }
.stat-icon { width: 43px; height: 43px; }
.stat-icon.purple { background: #eef2ff; color: #4f46e5; }
.stat-icon.green { background: #e9f9f0; color: #16a34a; }
.stat-icon.orange { background: #fff4e5; color: #ea580c; }
.stat-card p { margin: 0 0 6px; color: var(--text-secondary, #8490a4); font-size: 12px; }
.stat-card h2 { margin: 0; font-size: 23px; }
.content-card { overflow: hidden; background: var(--surface, white); border: 1px solid var(--border, #edf0f5); border-radius: 13px; }
.table-header { display: flex; justify-content: space-between; align-items: center; gap: 15px; padding: 21px; }
.table-header h2 { margin: 0 0 6px; font-size: 16px; }
.search-box { display: flex; align-items: center; gap: 9px; width: 260px; padding: 9px 12px; border: 1px solid var(--border, #e5e7eb); border-radius: 9px; color: #98a2b3; }
.search-box input { width: 100%; border: 0; outline: 0; background: transparent; color: var(--text-primary, #172033); }
.table-wrapper { width: 100%; overflow-x: auto; }
table { width: 100%; border-collapse: collapse; white-space: nowrap; }
th { padding: 13px 16px; text-align: left; background: var(--surface-muted, #f8fafc); color: var(--text-secondary, #8490a4); font-size: 11px; text-transform: uppercase; }
td { padding: 14px 16px; border-top: 1px solid var(--border, #edf0f5); font-size: 12px; }
.subtext { display: block; margin-top: 4px; color: var(--text-secondary, #98a2b3); font-size: 10px; }
.status { display: inline-block; padding: 5px 9px; border-radius: 20px; font-size: 10px; font-weight: 600; }
.status.active { background: #e9f9f0; color: #15803d; }
.status.inactive { background: #f1f3f5; color: #64748b; }
.action-btn { display: grid; place-items: center; width: 31px; height: 31px; border: 0; border-radius: 7px; cursor: pointer; }
.action-btn.edit { background: #eef2ff; color: #4f46e5; }
.action-btn.toggle { background: #fff4e5; color: #c2410c; }
.action-btn.delete { background: #feecec; color: #dc2626; }
.state-message { min-height: 210px; display: flex; flex-direction: column; justify-content: center; align-items: center; gap: 10px; color: var(--text-secondary, #8490a4); }
.state-message h3, .state-message p { margin: 0; }
.table-footer { padding: 14px 20px; border-top: 1px solid var(--border, #edf0f5); color: var(--text-secondary, #8490a4); font-size: 11px; }
.error-banner, .form-error { display: flex; gap: 9px; padding: 12px 15px; margin-bottom: 17px; border-radius: 9px; background: #fff1f0; color: #c62828; font-size: 13px; }
.modal-overlay { position: fixed; inset: 0; z-index: 1000; display: grid; place-items: center; padding: 20px; background: #0f172a80; overflow-y: auto; }
.modal-card { width: 100%; max-width: 520px; max-height: 90vh; overflow-y: auto; padding: 24px; border-radius: 15px; background: var(--surface, white); }
.modal-header { display: flex; justify-content: space-between; margin-bottom: 22px; }
.modal-header h2 { margin: 0 0 6px; font-size: 19px; }
.modal-header p { margin: 0; color: var(--text-secondary, #8490a4); font-size: 12px; }
.close-btn { border: 0; background: transparent; cursor: pointer; color: var(--text-secondary, #8490a4); }
.form-group { display: flex; flex-direction: column; gap: 7px; margin-bottom: 16px; }
.form-group label { font-size: 12px; font-weight: 600; }
.form-group input, .form-group textarea { box-sizing: border-box; width: 100%; padding: 10px 11px; border: 1px solid var(--border, #e5e7eb); border-radius: 8px; background: var(--surface, white); color: var(--text-primary, #172033); font-size: 13px; }
.checkbox-label { display: flex; align-items: center; gap: 9px; margin: 5px 0 20px; font-size: 12px; }
.modal-actions { display: flex; justify-content: flex-end; gap: 10px; padding-top: 17px; border-top: 1px solid var(--border, #edf0f5); }
.spin { animation: spin 1s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
@media (max-width: 700px) { .page-header, .table-header { align-items: stretch; flex-direction: column; } .header-actions { width: 100%; } .header-actions button { flex: 1; } .stats-grid { grid-template-columns: 1fr; } .search-box { width: auto; } }
</style>
