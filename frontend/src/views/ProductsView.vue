<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import {
  Package,
  Plus,
  Search,
  Pencil,
  Trash2,
  RefreshCw,
  AlertTriangle,
  X,
  Boxes,
} from 'lucide-vue-next'

import ProductImage from '../components/products/ProductImage.vue'
import productService from '../services/productService'
import productCategoryService from '../services/productCategoryService'
import { useAuth } from '../stores/auth'

const { isAdmin } = useAuth()
const categories = ref([])
const categoriesLoading = ref(false)
const products = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const searchQuery = ref('')
const showForm = ref(false)
const editingId = ref(null)

const MAX_PICTURE_BYTES = 2 * 1024 * 1024
const PICTURE_TYPES = ['image/jpeg', 'image/png', 'image/webp']

const pictureFile = ref(null)
const picturePreview = ref('')
const removePicture = ref(false)
const viewingProduct = ref(null)

const editingProduct = computed(
  () =>
    products.value.find((product) => product.id === editingId.value) || {
      id: null,
      imageVersion: null,
      name: form.value.name,
    },
)

function clearPicture() {
  if (picturePreview.value) URL.revokeObjectURL(picturePreview.value)
  picturePreview.value = ''
  pictureFile.value = null
  removePicture.value = false
}

function choosePicture(event) {
  const file = event.target.files[0]
  clearPicture()
  error.value = ''

  if (!file) return

  if (!PICTURE_TYPES.includes(file.type) || file.size > MAX_PICTURE_BYTES) {
    error.value = 'Choose a JPG, PNG or WEBP picture of 2 MB or less.'
    event.target.value = ''
    return
  }

  pictureFile.value = file
  picturePreview.value = URL.createObjectURL(file)
}

onBeforeUnmount(clearPicture)

const fetchCategories = async () => {
  categoriesLoading.value = true

  try {
    const response = await productCategoryService.getActive()
    categories.value = response.data
  } catch (error) {
    console.error('Failed to load categories:', error)
  } finally {
    categoriesLoading.value = false
  }
}

const emptyForm = () => ({
  name: '',
  sku: '',
  description: '',
  categoryId: '',
  price: '',
  averageCost: '',
  stockQuantity: 0,
  lowStockThreshold: 5,
  active: true,
})

const form = ref(emptyForm())

const filteredProducts = computed(() => {
  const query = searchQuery.value.trim().toLowerCase()

  if (!query) return products.value

  return products.value.filter(
    (product) =>
      product.name?.toLowerCase().includes(query) ||
      product.sku?.toLowerCase().includes(query) ||
      product.category?.name?.toLowerCase().includes(query),
  )
})

const totalProducts = computed(() => products.value.length)

const activeProducts = computed(() => products.value.filter((product) => product.active).length)

const lowStockProducts = computed(
  () =>
    products.value.filter((product) => product.stockQuantity <= product.lowStockThreshold).length,
)

const totalStock = computed(() =>
  products.value.reduce((total, product) => total + Number(product.stockQuantity || 0), 0),
)

function stockStatus(product) {
  if (product.stockQuantity === 0) return 'Out of Stock'
  if (product.stockQuantity <= product.lowStockThreshold) return 'Low Stock'
  return 'In Stock'
}

function stockClass(product) {
  if (product.stockQuantity === 0) return 'out'
  if (product.stockQuantity <= product.lowStockThreshold) return 'low'
  return 'in'
}

async function fetchProducts() {
  loading.value = true
  error.value = ''

  try {
    const response = await productService.getAll()
    products.value = response.data
  } catch (err) {
    error.value = err.response?.data?.message || 'Unable to load products. Please try again.'
  } finally {
    loading.value = false
  }
}

function openAddForm() {
  editingId.value = null
  form.value = emptyForm()
  clearPicture()
  error.value = ''
  showForm.value = true
}

function openEditForm(product) {
  viewingProduct.value = null
  editingId.value = product.id
  clearPicture()

  form.value = {
    name: product.name,
    sku: product.sku,
    description: product.description || '',
    categoryId: product.category?.id ?? '',
    price: product.price,
    stockQuantity: product.stockQuantity,
    lowStockThreshold: product.lowStockThreshold,
    active: product.active,
  }

  error.value = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
  editingId.value = null
  form.value = emptyForm()
  clearPicture()
}

async function saveProduct() {
  error.value = ''

  if (
    !form.value.name.trim() ||
    !form.value.sku.trim() ||
    !form.value.categoryId ||
    Number(form.value.price) <= 0 ||
    form.value.stockQuantity < 0 ||
    form.value.lowStockThreshold < 0
  ) {
    error.value = 'Please enter valid product details.'
    return
  }

  if (!editingId.value && Number(form.value.averageCost) < 0) {
    error.value = 'Cost price cannot be negative.'
    return
  }

  saving.value = true
  const payload = {
    name: form.value.name.trim(),
    sku: form.value.sku.trim(),
    description: form.value.description,
    category: {
      id: Number(form.value.categoryId),
    },
    price: Number(form.value.price),
    stockQuantity: Number(form.value.stockQuantity),
    lowStockThreshold: Number(form.value.lowStockThreshold),
    active: form.value.active,
  }

  // After creation the cost is kept up to date by purchases
  if (!editingId.value && form.value.averageCost !== '') {
    payload.averageCost = Number(form.value.averageCost)
  }

  try {
    if (editingId.value) {
      await productService.update(editingId.value, payload)
    } else {
      const response = await productService.create(payload)
      // If the picture fails now, saving again must not create a second product
      editingId.value = response.data.id
    }
  } catch (err) {
    error.value =
      err.response?.data?.message || 'Unable to save product. Please check the information.'
    saving.value = false
    return
  }

  try {
    if (pictureFile.value) {
      await productService.uploadImage(editingId.value, pictureFile.value)
    } else if (removePicture.value) {
      await productService.deleteImage(editingId.value)
    }

    closeForm()
    await fetchProducts()
  } catch (err) {
    await fetchProducts()
    error.value = `The product was saved, but the picture was not. ${
      err.response?.data?.message || 'Please try again.'
    }`
  } finally {
    saving.value = false
  }
}

async function deleteProduct(product) {
  const confirmed = window.confirm(`Are you sure you want to delete "${product.name}"?`)

  if (!confirmed) return

  error.value = ''

  try {
    await productService.delete(product.id)
    await fetchProducts()
  } catch (err) {
    error.value = err.response?.data?.message || 'Unable to delete product.'
  }
}

function formatPrice(price) {
  return new Intl.NumberFormat('en-PK', {
    style: 'currency',
    currency: 'PKR',
    maximumFractionDigits: 2,
  }).format(price || 0)
}

onMounted(() => {
  fetchProducts()
  fetchCategories()
})

const paging = useTable(filteredProducts, {
  name: 'name',
  sku: 'sku',
  category: 'category.name',
  price: (row) => Number(row.price),
  stock: 'stockQuantity',
  status: (row) => stockStatus(row),
  active: (row) => (row.active ? 'Active' : 'Inactive'),
})
</script>

<template>
  <div class="products-page">
    <!-- Page Header -->
    <div class="page-header">
      <div>
        <div class="page-title">
          <div class="title-icon">
            <Package :size="23" />
          </div>

          <div>
            <h1>Products</h1>
            <p>Manage your products and inventory.</p>
          </div>
        </div>
      </div>

      <div class="header-actions">
        <button class="btn-secondary" @click="fetchProducts">
          <RefreshCw :size="16" />
          Refresh
        </button>

        <button class="btn-primary" @click="openAddForm">
          <Plus :size="18" />
          Add Product
        </button>
      </div>
    </div>

    <!-- Error -->
    <div v-if="error && !showForm" class="error-banner">
      <AlertTriangle :size="18" />
      {{ error }}
    </div>

    <!-- Summary Cards -->
    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon purple">
          <Package :size="21" />
        </div>
        <div>
          <p>Total Products</p>
          <h2>{{ totalProducts }}</h2>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon green">
          <Boxes :size="21" />
        </div>
        <div>
          <p>Active Products</p>
          <h2>{{ activeProducts }}</h2>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon orange">
          <AlertTriangle :size="21" />
        </div>
        <div>
          <p>Low Stock Products</p>
          <h2>{{ lowStockProducts }}</h2>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon blue">
          <Package :size="21" />
        </div>
        <div>
          <p>Total Stock Units</p>
          <h2>{{ totalStock.toLocaleString() }}</h2>
        </div>
      </div>
    </div>

    <!-- Products Table -->
    <div class="content-card">
      <div class="table-header">
        <div>
          <h2>All Products</h2>
          <p>View and manage your inventory items.</p>
        </div>

        <div class="search-box">
          <Search :size="17" />
          <input v-model="searchQuery" type="text" placeholder="Search products..." />
        </div>
      </div>

      <div v-if="loading" class="state-message">
        <RefreshCw class="spin" :size="22" />
        <p>Loading products...</p>
      </div>

      <div v-else-if="filteredProducts.length === 0" class="state-message">
        <Package :size="36" />
        <h3>No products found</h3>
        <p>
          {{ searchQuery ? 'Try another search term.' : 'Start by adding your first product.' }}
        </p>

        <button v-if="!searchQuery" class="btn-primary" @click="openAddForm">
          <Plus :size="17" />
          Add Product
        </button>
      </div>

      <div v-else class="table-wrapper">
        <table>
          <thead>
            <tr>
              <SortHeader :table="paging" column="name">Product</SortHeader>
              <SortHeader :table="paging" column="sku">SKU</SortHeader>
              <SortHeader :table="paging" column="category">Category</SortHeader>
              <SortHeader :table="paging" column="price">Price</SortHeader>
              <SortHeader :table="paging" column="stock">Stock</SortHeader>
              <SortHeader :table="paging" column="status">Status</SortHeader>
              <SortHeader :table="paging" column="active">Availability</SortHeader>
              <th>Actions</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="product in paging.rows" :key="product.id">
              <td>
                <div class="product-name">
                  <ProductImage :product="product" />
                  <div>
                    <button type="button" class="name-link" @click="viewingProduct = product">
                      {{ product.name }}
                    </button>
                    <small>#{{ product.id }}</small>
                  </div>
                </div>
              </td>

              <td>{{ product.sku }}</td>
              <td>{{ product.category?.name || 'Uncategorized' }}</td>
              <td class="price">{{ formatPrice(product.price) }}</td>
              <td>
                <strong>{{ product.stockQuantity }}</strong>
                <small class="threshold"> Threshold: {{ product.lowStockThreshold }} </small>
              </td>

              <td>
                <span class="status-badge" :class="stockClass(product)">
                  {{ stockStatus(product) }}
                </span>
              </td>

              <td>
                <span class="availability" :class="product.active ? 'available' : 'inactive'">
                  {{ product.active ? 'Active' : 'Inactive' }}
                </span>
              </td>

              <td>
                <div class="actions">
                  <button
                    class="action-btn edit"
                    title="Edit product"
                    @click="openEditForm(product)"
                  >
                    <Pencil :size="16" />
                  </button>

                  <button
                    v-if="isAdmin"
                    class="action-btn delete"
                    title="Delete product"
                    @click="deleteProduct(product)"
                  >
                    <Trash2 :size="16" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <TablePager :table="paging" />

      <div v-if="!loading && filteredProducts.length" class="table-footer">
        {{ filteredProducts.length }} of {{ totalProducts }} products match
      </div>
    </div>

    <!-- Product Details Modal -->
    <div v-if="viewingProduct" class="modal-overlay" @click.self="viewingProduct = null">
      <div class="modal-card details-card">
        <div class="modal-header">
          <div>
            <h2>{{ viewingProduct.name }}</h2>
            <p>{{ viewingProduct.sku }}</p>
          </div>

          <button class="close-btn" @click="viewingProduct = null">
            <X :size="20" />
          </button>
        </div>

        <div class="details-picture">
          <ProductImage :product="viewingProduct" :size="260" />
        </div>

        <dl class="details-list">
          <dt>Category</dt>
          <dd>{{ viewingProduct.category?.name || 'Uncategorized' }}</dd>
          <dt>Price</dt>
          <dd>{{ formatPrice(viewingProduct.price) }}</dd>
          <dt>Stock</dt>
          <dd>{{ viewingProduct.stockQuantity }} ({{ stockStatus(viewingProduct) }})</dd>
          <dt>Availability</dt>
          <dd>{{ viewingProduct.active ? 'Active' : 'Inactive' }}</dd>
          <dt>Description</dt>
          <dd>{{ viewingProduct.description || 'No description' }}</dd>
        </dl>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" @click="viewingProduct = null">Close</button>
          <button type="button" class="btn-primary" @click="openEditForm(viewingProduct)">
            Edit Product
          </button>
        </div>
      </div>
    </div>

    <!-- Add/Edit Product Modal -->
    <div v-if="showForm" class="modal-overlay" @click.self="closeForm">
      <div class="modal-card">
        <div class="modal-header">
          <div>
            <h2>{{ editingId ? 'Edit Product' : 'Add New Product' }}</h2>
            <p>Enter the product information below.</p>
          </div>

          <button class="close-btn" @click="closeForm">
            <X :size="20" />
          </button>
        </div>

        <form @submit.prevent="saveProduct">
          <div v-if="error" class="form-error">
            {{ error }}
          </div>

          <div class="form-grid">
            <div class="form-group">
              <label>Product Name *</label>
              <input v-model="form.name" type="text" placeholder="Wireless Mouse" required />
            </div>

            <div class="form-group">
              <label>SKU *</label>
              <input v-model="form.sku" type="text" placeholder="ELEC-001" required />
            </div>

            <div class="form-group">
              <label for="category">Category *</label>

              <select id="category" v-model="form.categoryId" required>
                <option value="" disabled>Select a category</option>

                <option v-for="category in categories" :key="category.id" :value="category.id">
                  {{ category.name }}
                </option>
              </select>

              <small v-if="categoriesLoading"> Loading categories... </small>

              <small v-else-if="categories.length === 0">
                No active categories available. Create a category first.
              </small>
            </div>

            <div class="form-group">
              <label>Price (PKR) *</label>
              <input
                v-model.number="form.price"
                type="number"
                min="0.01"
                step="0.01"
                placeholder="2500"
                required
              />
            </div>

            <div v-if="!editingId" class="form-group">
              <label>Cost Price (PKR)</label>
              <input
                v-model="form.averageCost"
                type="number"
                min="0"
                step="0.01"
                placeholder="What you pay per unit"
              />
            </div>

            <div v-if="!editingId" class="form-group">
              <label>Initial Stock Quantity *</label>
              <input v-model.number="form.stockQuantity" type="number" min="0" required />
            </div>

           <div v-if="!editingId" class="form-group">
             <label>Low Stock Threshold *</label>
             <input
               v-model.number="form.lowStockThreshold"
               type="number"
               min="0"
               required
             />
           </div>
          </div>

          <div class="form-group full-width">
            <label for="picture">Picture</label>

            <div class="picture-field">
              <div v-if="picturePreview" class="picture-preview">
                <img :src="picturePreview" alt="Chosen picture" />
              </div>
              <ProductImage
                v-else
                :product="removePicture ? { ...editingProduct, imageVersion: null } : editingProduct"
                :size="72"
              />

              <div>
                <input
                  id="picture"
                  :key="`${editingId}-${removePicture}`"
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  @change="choosePicture"
                />
                <small>JPG, PNG or WEBP, up to 2 MB.</small>

                <label v-if="isAdmin && editingProduct.imageVersion" class="checkbox-label">
                  <input
                    v-model="removePicture"
                    type="checkbox"
                    :disabled="Boolean(pictureFile)"
                  />
                  Remove current picture
                </label>
              </div>
            </div>
          </div>

          <div class="form-group full-width">
            <label>Description</label>
            <textarea
              v-model="form.description"
              rows="3"
              placeholder="Enter product details..."
            ></textarea>
          </div>

          <label class="checkbox-label">
            <input v-model="form.active" type="checkbox" />
            Product is active
          </label>

          <div class="modal-actions">
            <button type="button" class="btn-secondary" @click="closeForm">Cancel</button>

            <button type="submit" class="btn-primary" :disabled="saving">
              {{ saving ? 'Saving...' : editingId ? 'Update Product' : 'Save Product' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.products-page {
  padding: 4px 0 24px;
  color: var(--text-primary, #172033);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  margin-bottom: 26px;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 14px;
}

.title-icon {
  width: 48px;
  height: 48px;
  display: grid;
  place-items: center;
  background: #eef2ff;
  color: #4f46e5;
  border-radius: 13px;
}

.page-header h1 {
  font-size: 25px;
  margin: 0 0 5px;
}

.page-header p,
.table-header p {
  margin: 0;
  color: var(--text-secondary, #8490a4);
  font-size: 13px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.btn-primary,
.btn-secondary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 10px 15px;
  border-radius: 9px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  border: 1px solid transparent;
}

.btn-primary {
  color: white;
  background: #4f46e5;
}

.btn-primary:hover {
  background: #4338ca;
}

.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-secondary {
  color: var(--text-primary, #344054);
  background: var(--surface, white);
  border-color: var(--border, #e5e7eb);
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 23px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 20px;
  background: var(--surface, white);
  border: 1px solid var(--border, #edf0f5);
  border-radius: 13px;
}

.stat-icon {
  width: 43px;
  height: 43px;
  display: grid;
  place-items: center;
  border-radius: 11px;
}

.stat-icon.purple {
  background: #eef2ff;
  color: #4f46e5;
}
.stat-icon.green {
  background: #e9f9f0;
  color: #16a34a;
}
.stat-icon.orange {
  background: #fff4e5;
  color: #ea580c;
}
.stat-icon.blue {
  background: #eaf4ff;
  color: #2563eb;
}

.stat-card p {
  color: var(--text-secondary, #8490a4);
  font-size: 12px;
  margin: 0 0 6px;
}

.stat-card h2 {
  font-size: 23px;
  margin: 0;
}

.content-card {
  background: var(--surface, white);
  border: 1px solid var(--border, #edf0f5);
  border-radius: 13px;
  overflow: hidden;
}

.table-header {
  padding: 21px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
}

.table-header h2 {
  margin: 0 0 6px;
  font-size: 16px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 12px;
  border: 1px solid var(--border, #e5e7eb);
  border-radius: 9px;
  color: #98a2b3;
  width: 260px;
}

.search-box input {
  border: none;
  outline: none;
  background: transparent;
  color: inherit;
  width: 100%;
  font-size: 13px;
}

.table-wrapper {
  width: 100%;
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  white-space: nowrap;
}

th {
  text-align: left;
  background: var(--surface-muted, #f8fafc);
  color: var(--text-secondary, #8490a4);
  font-size: 11px;
  text-transform: uppercase;
  letter-spacing: 0.4px;
  padding: 13px 16px;
}

td {
  padding: 14px 16px;
  border-top: 1px solid var(--border, #edf0f5);
  font-size: 12px;
}

.product-name {
  display: flex;
  align-items: center;
  gap: 10px;
}

.product-avatar {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: #eef2ff;
  color: #4f46e5;
}

.product-name strong {
  display: block;
  font-size: 12px;
}

.product-name small,
.threshold {
  display: block;
  color: var(--text-secondary, #98a2b3);
  font-size: 10px;
  margin-top: 4px;
}

.price {
  font-weight: 600;
}

.status-badge,
.availability {
  display: inline-block;
  padding: 5px 9px;
  border-radius: 20px;
  font-size: 10px;
  font-weight: 600;
}

.status-badge.in {
  background: #e9f9f0;
  color: #15803d;
}
.status-badge.low {
  background: #fff4e5;
  color: #c2410c;
}
.status-badge.out {
  background: #feecec;
  color: #dc2626;
}

.availability.available {
  background: #e9f9f0;
  color: #15803d;
}
.availability.inactive {
  background: #f1f3f5;
  color: #64748b;
}

.actions {
  display: flex;
  gap: 7px;
}

.action-btn {
  width: 31px;
  height: 31px;
  display: grid;
  place-items: center;
  border-radius: 7px;
  border: none;
  cursor: pointer;
}

.action-btn.edit {
  background: #eef2ff;
  color: #4f46e5;
}
.action-btn.delete {
  background: #feecec;
  color: #dc2626;
}

.state-message {
  min-height: 230px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: var(--text-secondary, #8490a4);
  text-align: center;
}

.state-message h3 {
  margin: 0;
  color: var(--text-primary, #172033);
}

.state-message p {
  margin: 0 0 8px;
  font-size: 13px;
}

.table-footer {
  padding: 14px 20px;
  border-top: 1px solid var(--border, #edf0f5);
  color: var(--text-secondary, #8490a4);
  font-size: 11px;
}

.error-banner,
.form-error {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 12px 15px;
  margin-bottom: 17px;
  border-radius: 9px;
  background: #fff1f0;
  color: #c62828;
  font-size: 13px;
}

.form-error {
  margin-bottom: 16px;
}

.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(15, 23, 42, 0.48);
  display: grid;
  place-items: center;
  padding: 20px;
  overflow-y: auto;
}

.modal-card {
  width: 100%;
  max-width: 620px;
  background: var(--surface, white);
  border-radius: 15px;
  padding: 24px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.16);
  max-height: 90vh;
  overflow-y: auto;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 23px;
}

.modal-header h2 {
  margin: 0 0 6px;
  font-size: 19px;
}

.modal-header p {
  margin: 0;
  color: var(--text-secondary, #8490a4);
  font-size: 12px;
}

.close-btn {
  border: none;
  background: transparent;
  color: var(--text-secondary, #8490a4);
  cursor: pointer;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 15px;
}

.form-group label {
  font-size: 12px;
  font-weight: 600;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 10px 11px;
  border: 1px solid var(--border, #e5e7eb);
  border-radius: 8px;
  background: var(--surface, white);
  color: var(--text-primary, #172033);
  font-size: 13px;
  outline: none;
}

.form-group input:focus,
.form-group select:focus,
.form-group textarea:focus {
  border-color: #6366f1;
}

.form-group textarea {
  resize: vertical;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 12px;
  margin: 3px 0 20px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  border-top: 1px solid var(--border, #edf0f5);
  padding-top: 17px;
}

.name-link {
  display: block;
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}
.name-link:hover {
  color: #4f46e5;
  text-decoration: underline;
}
.picture-field {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
}
.picture-field small {
  display: block;
  margin-top: 6px;
}
.picture-field input[type='file'] {
  max-width: 100%;
}
.picture-preview {
  width: 72px;
  height: 72px;
  overflow: hidden;
  border-radius: 9px;
}
.picture-preview img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}
.details-picture {
  display: flex;
  justify-content: center;
  padding: 0;
}
.details-list {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 9px 18px;
  padding: 0;
  font-size: 13px;
}
.details-list dt {
  color: var(--text-secondary, #8490a4);
}
.details-list dd {
  margin: 0;
  overflow-wrap: anywhere;
}

@media (max-width: 1000px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 650px) {
  .page-header,
  .table-header {
    align-items: stretch;
    flex-direction: column;
  }

  .header-actions {
    width: 100%;
  }

  .header-actions button {
    flex: 1;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }

  .search-box {
    width: auto;
  }

  .form-grid {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .modal-card {
    padding: 18px;
  }
}
</style>
