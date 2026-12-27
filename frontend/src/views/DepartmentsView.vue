
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue';
import {
    Building2, Plus, Search, Pencil, Trash2,
    X, RefreshCw, LoaderCircle
} from 'lucide-vue-next';
import api from '../services/api';
import { useAuth } from '../stores/auth';

const { isAdmin } = useAuth();

const departments = ref([]);
const loading = ref(false);
const saving = ref(false);
const search = ref('');
const error = ref('');
const showModal = ref(false);
const editingId = ref(null);

const form = ref({
    name: '',
    description: ''
});

const filteredDepartments = computed(() => {
    const term = search.value.toLowerCase().trim();

    return departments.value.filter(department =>
        department.name?.toLowerCase().includes(term) ||
        department.description?.toLowerCase().includes(term)
    );
});

async function fetchDepartments() {
    loading.value = true;
    error.value = '';

    try {
        const response = await api.get('/departments');
        departments.value = response.data;
    } catch (err) {
        console.error(err);
        error.value = 'Unable to load departments. Check your backend.';
    } finally {
        loading.value = false;
    }
}

function openAddModal() {
    editingId.value = null;
    form.value = { name: '', description: '' };
    error.value = '';
    showModal.value = true;
}

function openEditModal(department) {
    editingId.value = department.id;
    form.value = {
        name: department.name,
        description: department.description || ''
    };
    error.value = '';
    showModal.value = true;
}

function closeModal() {
    showModal.value = false;
    editingId.value = null;
}

async function saveDepartment() {
    error.value = '';

    if (!form.value.name.trim()) {
        error.value = 'Department name is required.';
        return;
    }

    saving.value = true;

    const payload = {
        name: form.value.name.trim(),
        description: form.value.description.trim()
    };

    try {
        if (editingId.value) {
            await api.put(`/departments/${editingId.value}`, payload);
        } else {
            await api.post('/departments', payload);
        }

        closeModal();
        await fetchDepartments();
    } catch (err) {
        console.error(err);

        if (err.response?.status === 409) {
            error.value = 'This department already exists.';
        } else {
            error.value =
                err.response?.data?.message ||
                'Unable to save department.';
        }
    } finally {
        saving.value = false;
    }
}

async function deleteDepartment(department) {
    const confirmed = window.confirm(
        `Are you sure you want to delete ${department.name}?`
    );

    if (!confirmed) return;

    try {
        await api.delete(`/departments/${department.id}`);
        await fetchDepartments();
    } catch (err) {
        console.error(err);
        error.value = err.response?.data?.message || 'Unable to delete department.';
    }
}

onMounted(fetchDepartments);

const paging = useTable(filteredDepartments, {
  name: 'name',
  description: 'description',
  created: 'createdAt',
})
</script>

<template>
    <div class="departments-page">

        <div class="page-heading">
            <div>
                <h1>Departments</h1>
                <p>Organize and manage your business departments.</p>
            </div>

            <button v-if="isAdmin" class="primary-btn" @click="openAddModal">
                <Plus :size="18" />
                Add Department
            </button>
        </div>

        <div class="summary-card">
            <div class="summary-icon">
                <Building2 :size="23" />
            </div>
            <div>
                <p>Total Departments</p>
                <h2>{{ departments.length }}</h2>
            </div>
        </div>

        <div class="toolbar">
            <div class="search-box">
                <Search :size="18" />
                <input
                    v-model="search"
                    placeholder="Search departments..."
                />
            </div>

            <button class="refresh-btn" @click="fetchDepartments">
                <RefreshCw :size="18" />
            </button>
        </div>

        <div v-if="error && !showModal" class="error-message">
            {{ error }}
        </div>

        <div class="table-card">
            <div class="table-heading">
                <div>
                    <h3>All Departments</h3>
                    <p>{{ filteredDepartments.length }} departments found</p>
                </div>
            </div>

            <div v-if="loading" class="empty-state">
                <LoaderCircle class="spin" :size="28" />
                Loading departments...
            </div>

            <div v-else-if="filteredDepartments.length === 0"
                 class="empty-state">
                <Building2 :size="38" />
                <h3>No departments found</h3>
                <p>Add a department to get started.</p>
            </div>

            <div v-else class="table-scroll">
                <table>
                    <thead>
                        <tr>
                            <SortHeader :table="paging" column="name">DEPARTMENT</SortHeader>
                            <SortHeader :table="paging" column="description">DESCRIPTION</SortHeader>
                            <SortHeader :table="paging" column="created">CREATED DATE</SortHeader>
                            <th v-if="isAdmin">ACTIONS</th>
                        </tr>
                    </thead>

                    <tbody>
                        <tr v-for="department in paging.rows"
                            :key="department.id">
                            <td>
                                <div class="department-info">
                                    <div class="department-avatar">
                                        <Building2 :size="17" />
                                    </div>
                                    <strong>{{ department.name }}</strong>
                                </div>
                            </td>

                            <td>{{ department.description || '—' }}</td>

                            <td>{{ department.createdAt || '—' }}</td>

                            <td v-if="isAdmin">
                                <div class="actions">
                                    <button
                                        class="edit-btn"
                                        title="Edit"
                                        @click="openEditModal(department)"
                                    >
                                        <Pencil :size="16" />
                                    </button>

                                    <button
                                        class="delete-btn"
                                        title="Delete"
                                        @click="deleteDepartment(department)"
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
        </div>

        <!-- Add / Edit Modal -->
        <div v-if="showModal"
             class="modal-overlay"
             @click.self="closeModal">

            <div class="modal">
                <div class="modal-header">
                    <div>
                        <h2>
                            {{ editingId ? 'Edit Department' : 'Add Department' }}
                        </h2>
                        <p>Enter department information.</p>
                    </div>

                    <button class="close-btn" @click="closeModal">
                        <X :size="20" />
                    </button>
                </div>

                <form @submit.prevent="saveDepartment">
                    <div class="form-group">
                        <label>Department Name</label>
                        <input
                            v-model="form.name"
                            type="text"
                            placeholder="e.g. Engineering"
                            required
                        />
                    </div>

                    <div class="form-group">
                        <label>Description</label>
                        <textarea
                            v-model="form.description"
                            rows="4"
                            placeholder="Describe this department..."
                        ></textarea>
                    </div>

                    <div v-if="error" class="error-message modal-error">
                        {{ error }}
                    </div>

                    <div class="modal-actions">
                        <button type="button"
                                class="cancel-btn"
                                @click="closeModal">
                            Cancel
                        </button>

                        <button type="submit"
                                class="primary-btn"
                                :disabled="saving">
                            {{ saving ? 'Saving...' :
                               editingId ? 'Update Department' : 'Save Department' }}
                        </button>
                    </div>
                </form>
            </div>
        </div>

    </div>
</template>

<style scoped>
.departments-page {
    max-width: 1500px;
    margin: auto;
    color: #172033;
}

.page-heading {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 20px;
    margin-bottom: 26px;
}

.page-heading h1 {
    font-size: 27px;
    margin: 0 0 7px;
}

.page-heading p,
.summary-card p,
.table-heading p {
    color: #8993a5;
    font-size: 13px;
    margin: 0;
}

.primary-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    background: #315ee7;
    color: white;
    border: none;
    border-radius: 8px;
    padding: 11px 16px;
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
}

.primary-btn:hover {
    background: #244bc5;
}

.primary-btn:disabled {
    opacity: .6;
    cursor: not-allowed;
}

.summary-card {
    display: flex;
    align-items: center;
    gap: 15px;
    width: 250px;
    padding: 20px;
    background: white;
    border: 1px solid #e9edf4;
    border-radius: 12px;
    margin-bottom: 22px;
}

.summary-icon {
    width: 46px;
    height: 46px;
    display: grid;
    place-items: center;
    background: #edf2ff;
    color: #315ee7;
    border-radius: 10px;
}

.summary-card h2 {
    font-size: 24px;
    margin: 4px 0 0;
}

.toolbar {
    display: flex;
    gap: 12px;
    margin-bottom: 18px;
}

.search-box {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    max-width: 450px;
    background: white;
    border: 1px solid #e5eaf1;
    border-radius: 8px;
    padding: 0 13px;
    color: #8993a5;
}

.search-box input {
    width: 100%;
    border: none;
    outline: none;
    padding: 12px 0;
    font-size: 13px;
}

.refresh-btn,
.edit-btn,
.delete-btn,
.close-btn {
    display: grid;
    place-items: center;
    border: 1px solid #e5eaf1;
    background: white;
    border-radius: 8px;
    color: #64748b;
    cursor: pointer;
}

.refresh-btn {
    width: 42px;
}

.table-card {
    background: white;
    border: 1px solid #e9edf4;
    border-radius: 12px;
    overflow: hidden;
}

.table-heading {
    padding: 20px 22px;
    border-bottom: 1px solid #edf0f5;
}

.table-heading h3 {
    font-size: 15px;
    margin: 0 0 6px;
}

.table-scroll {
    overflow-x: auto;
}

table {
    width: 100%;
    border-collapse: collapse;
    text-align: left;
    white-space: nowrap;
}

th {
    background: #f9fafc;
    color: #8993a5;
    font-size: 10px;
    letter-spacing: .6px;
    padding: 14px 20px;
}

td {
    padding: 15px 20px;
    border-top: 1px solid #f0f2f6;
    font-size: 12px;
    color: #64748b;
}

.department-info {
    display: flex;
    align-items: center;
    gap: 11px;
}

.department-info strong {
    color: #172033;
    font-size: 13px;
}

.department-avatar {
    width: 36px;
    height: 36px;
    display: grid;
    place-items: center;
    border-radius: 9px;
    background: #edf2ff;
    color: #315ee7;
}

.actions {
    display: flex;
    gap: 8px;
}

.edit-btn,
.delete-btn {
    width: 32px;
    height: 32px;
}

.edit-btn:hover {
    color: #315ee7;
    background: #edf2ff;
}

.delete-btn:hover {
    color: #dc4545;
    background: #fff0f0;
}

.empty-state {
    min-height: 210px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
    color: #8993a5;
    font-size: 13px;
}

.empty-state h3 {
    color: #263449;
    margin: 5px 0 0;
}

.empty-state p {
    margin: 0;
}

.spin {
    animation: spin 1s linear infinite;
}

@keyframes spin {
    to { transform: rotate(360deg); }
}

.error-message {
    background: #fff1f1;
    color: #c03939;
    border: 1px solid #ffdada;
    padding: 11px 14px;
    border-radius: 8px;
    font-size: 13px;
    margin-bottom: 15px;
}

.modal-overlay {
    position: fixed;
    inset: 0;
    z-index: 50;
    background: rgba(15, 23, 42, .48);
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 18px;
}

.modal {
    width: 100%;
    max-width: 500px;
    background: white;
    border-radius: 14px;
    padding: 25px;
    max-height: 90vh;
    overflow-y: auto;
}

.modal-header {
    display: flex;
    justify-content: space-between;
    margin-bottom: 25px;
}

.modal-header h2 {
    font-size: 19px;
    margin: 0 0 6px;
}

.modal-header p {
    color: #8993a5;
    font-size: 12px;
    margin: 0;
}

.close-btn {
    width: 34px;
    height: 34px;
}

.form-group {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-bottom: 18px;
}

.form-group label {
    font-size: 12px;
    color: #475569;
    font-weight: 600;
}

.form-group input,
.form-group textarea {
    width: 100%;
    border: 1px solid #e1e7ef;
    border-radius: 8px;
    padding: 11px;
    outline: none;
    font: inherit;
    font-size: 13px;
}

.form-group input:focus,
.form-group textarea:focus {
    border-color: #315ee7;
}

.form-group textarea {
    resize: vertical;
}

.modal-error {
    margin-top: 10px;
}

.modal-actions {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    margin-top: 25px;
}

.cancel-btn {
    background: white;
    border: 1px solid #e1e7ef;
    border-radius: 8px;
    padding: 10px 16px;
    cursor: pointer;
    color: #475569;
}

@media (max-width: 650px) {
    .page-heading {
        align-items: flex-start;
        flex-direction: column;
    }

    .summary-card {
        width: 100%;
    }
}
</style>
