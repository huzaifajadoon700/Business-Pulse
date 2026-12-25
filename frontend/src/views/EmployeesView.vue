
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue';
import {
    Users, Plus, Search, Pencil, Trash2, X,
    LoaderCircle, RefreshCw, Mail, Building2,
    Eye, Wallet, CalendarDays
} from 'lucide-vue-next';
import api from '../services/api';

const employees = ref([]);
const departments = ref([]);
const departmentsLoading = ref(false);
const loading = ref(false);
const saving = ref(false);
const error = ref('');
const search = ref('');
const departmentFilter = ref('All Departments');
const showModal = ref(false);
const editingId = ref(null);
const showDetailsModal = ref(false);
const selectedEmployee = ref(null);

const emptyForm = () => ({
    name: '',
    email: '',
    department: '',
    salary: '',
    joiningDate: ''
});

const form = ref(emptyForm());

const departmentOptions = computed(() => [
    'All Departments',
    ...departments.value.map(department => department.name)
]);

const filteredEmployees = computed(() => {
    const term = search.value.toLowerCase().trim();

    return employees.value.filter(employee => {
        const matchesSearch =
            employee.name?.toLowerCase().includes(term) ||
            employee.email?.toLowerCase().includes(term) ||
            employee.department?.toLowerCase().includes(term);

        const matchesDepartment =
            departmentFilter.value === 'All Departments' ||
            employee.department === departmentFilter.value;

        return matchesSearch && matchesDepartment;
    });
});

async function fetchEmployees() {
    loading.value = true;
    error.value = '';

    try {
        const response = await api.get('/employees');
        employees.value = response.data;
    } catch (err) {
        error.value = 'Could not load employees. Check that your backend is running.';
        console.error(err);
    } finally {
        loading.value = false;
    }
}

async function fetchDepartments() {
    departmentsLoading.value = true;

    try {
        const response = await api.get('/departments');
        departments.value = response.data;
    } catch (err) {
        console.error('Could not load departments:', err);
        error.value = 'Could not load departments. Please check the backend.';
    } finally {
        departmentsLoading.value = false;
    }
}

function openDetailsModal(employee) {
    selectedEmployee.value = employee;
    showDetailsModal.value = true;
}

function closeDetailsModal() {
    showDetailsModal.value = false;
    selectedEmployee.value = null;
}

function editSelectedEmployee() {
    const employee = selectedEmployee.value;
    closeDetailsModal();
    if (employee) openEditModal(employee);
}

function openAddModal() {
    editingId.value = null;
    form.value = emptyForm();
    error.value = '';
    showModal.value = true;
}

function openEditModal(employee) {
    editingId.value = employee.id;
    form.value = {
        name: employee.name,
        email: employee.email,
        department: employee.department,
        salary: employee.salary,
        joiningDate: employee.joiningDate
    };
    error.value = '';
    showModal.value = true;
}

function closeModal() {
    showModal.value = false;
    editingId.value = null;
    form.value = emptyForm();
}

async function saveEmployee() {
    error.value = '';

    if (
        !form.value.name.trim() ||
        !form.value.email.trim() ||
        !form.value.department.trim() ||
        !form.value.salary ||
        !form.value.joiningDate
    ) {
        error.value = 'Please complete all fields.';
        return;
    }

    saving.value = true;

    const payload = {
        name: form.value.name.trim(),
        email: form.value.email.trim(),
        department: form.value.department.trim(),
        salary: Number(form.value.salary),
        joiningDate: form.value.joiningDate
    };

    try {
        if (editingId.value) {
            await api.put(`/employees/${editingId.value}`, payload);
        } else {
            await api.post('/employees', payload);
        }

        closeModal();
        await fetchEmployees();
    } catch (err) {
        console.error(err);
        error.value =
            err.response?.data?.message ||
            'Unable to save employee. Check the details and try again.';
    } finally {
        saving.value = false;
    }
}

async function deleteEmployee(employee) {
    const confirmed = window.confirm(
        `Are you sure you want to delete ${employee.name}?`
    );

    if (!confirmed) return;

    try {
        await api.delete(`/employees/${employee.id}`);
        await fetchEmployees();
    } catch (err) {
        error.value =
            err.response?.data?.message ||
            'Could not delete employee. Please try again.';
        console.error(err);
    }
}

function formatSalary(salary) {
    return new Intl.NumberFormat('en-PK', {
        maximumFractionDigits: 0
    }).format(salary ?? 0);
}

onMounted(() => {
    fetchEmployees();
    fetchDepartments();
});

const paging = useTable(filteredEmployees, {
  name: 'name',
  department: 'department',
  salary: (row) => Number(row.salary),
  joined: 'joiningDate',
})
</script>

<template>
    <div class="employees-page">

        <!-- Page heading -->
        <div class="page-heading">
            <div>
                <h1>Employees</h1>
                <p>Manage your team and employee information.</p>
            </div>

            <button class="primary-btn" @click="openAddModal">
                <Plus :size="18" />
                Add Employee
            </button>
        </div>

        <!-- Summary -->
        <div class="summary-card">
            <div class="summary-icon">
                <Users :size="23" />
            </div>
            <div>
                <p>Total Employees</p>
                <h2>{{ employees.length }}</h2>
            </div>
        </div>

        <!-- Toolbar -->
        <div class="toolbar">
            <div class="search-box">
                <Search :size="18" />
                <input
                    v-model="search"
                    type="text"
                    placeholder="Search by name, email or department..."
                />
            </div>

            <select v-model="departmentFilter" class="department-select">
                <option
                    v-for="department in departmentOptions"
                    :key="department"
                    :value="department"
                >
                    {{ department }}
                </option>
            </select>

            <button class="refresh-btn" @click="fetchEmployees" title="Refresh">
                <RefreshCw :size="18" />
            </button>
        </div>

        <!-- Error -->
        <div v-if="error && !showModal" class="error-message">
            {{ error }}
        </div>

        <!-- Employee table -->
        <div class="table-card">
            <div class="table-heading">
                <div>
                    <h3>All Employees</h3>
                    <p>{{ filteredEmployees.length }} employees found</p>
                </div>
            </div>

            <div v-if="loading" class="loading-state">
                <LoaderCircle class="spin" :size="28" />
                <span>Loading employees...</span>
            </div>

            <div v-else-if="filteredEmployees.length === 0" class="empty-state">
                <Users :size="38" />
                <h3>No employees found</h3>
                <p>Try changing your search or add a new employee.</p>
            </div>

            <div v-else class="table-scroll">
                <table>
                    <thead>
                        <tr>
                            <SortHeader :table="paging" column="name">EMPLOYEE</SortHeader>
                            <SortHeader :table="paging" column="department">DEPARTMENT</SortHeader>
                            <SortHeader :table="paging" column="salary">SALARY</SortHeader>
                            <SortHeader :table="paging" column="joined">JOINING DATE</SortHeader>
                            <th>ACTIONS</th>
                        </tr>
                    </thead>

                    <tbody>
                        <tr v-for="employee in paging.rows" :key="employee.id">
                            <td>
                                <div class="employee-info">
                                    <div class="avatar">
                                        {{ employee.name?.charAt(0).toUpperCase() }}
                                    </div>
                                    <div>
                                        <strong>{{ employee.name }}</strong>
                                        <span>{{ employee.email }}</span>
                                    </div>
                                </div>
                            </td>

                            <td>
                                <span class="department-badge">
                                    {{ employee.department }}
                                </span>
                            </td>

                            <td class="salary">
                                Rs. {{ formatSalary(employee.salary) }}
                            </td>

                            <td>{{ employee.joiningDate }}</td>

                            <td>
                                <div class="actions">
                                    <button
                                        class="view-btn"
                                        title="View employee details"
                                        @click="openDetailsModal(employee)"
                                    >
                                        <Eye :size="16" />
                                    </button>

                                    <button
                                        class="edit-btn"
                                        title="Edit employee"
                                        @click="openEditModal(employee)"
                                    >
                                        <Pencil :size="16" />
                                    </button>

                                    <button
                                        class="delete-btn"
                                        title="Delete employee"
                                        @click="deleteEmployee(employee)"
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

        <!-- Employee Details Modal -->
        <div
            v-if="showDetailsModal && selectedEmployee"
            class="modal-overlay"
            @click.self="closeDetailsModal"
        >
            <div class="modal profile-modal">
                <div class="modal-header">
                    <div>
                        <h2>Employee Profile</h2>
                        <p>Complete employee information.</p>
                    </div>

                    <button class="close-btn" @click="closeDetailsModal">
                        <X :size="20" />
                    </button>
                </div>

                <div class="profile-content">
                    <div class="profile-top">
                        <div class="profile-avatar">
                            {{ selectedEmployee.name?.charAt(0).toUpperCase() }}
                        </div>

                        <div>
                            <h2>{{ selectedEmployee.name }}</h2>
                            <span>Employee #{{ selectedEmployee.id }}</span>
                        </div>
                    </div>

                    <div class="profile-details">
                        <div class="profile-detail">
                            <Mail :size="18" />
                            <div>
                                <span>Email Address</span>
                                <strong>{{ selectedEmployee.email }}</strong>
                            </div>
                        </div>

                        <div class="profile-detail">
                            <Building2 :size="18" />
                            <div>
                                <span>Department</span>
                                <strong>{{ selectedEmployee.department }}</strong>
                            </div>
                        </div>

                        <div class="profile-detail">
                            <Wallet :size="18" />
                            <div>
                                <span>Monthly Salary</span>
                                <strong>Rs. {{ formatSalary(selectedEmployee.salary) }}</strong>
                            </div>
                        </div>

                        <div class="profile-detail">
                            <CalendarDays :size="18" />
                            <div>
                                <span>Joining Date</span>
                                <strong>{{ selectedEmployee.joiningDate }}</strong>
                            </div>
                        </div>
                    </div>
                </div>

                <div class="modal-actions">
                    <button class="cancel-btn" @click="closeDetailsModal">
                        Close
                    </button>

                    <button class="primary-btn" @click="editSelectedEmployee">
                        <Pencil :size="15" />
                        Edit Employee
                    </button>
                </div>
            </div>
        </div>

        <!-- Add / Edit modal -->
        <div v-if="showModal" class="modal-overlay" @click.self="closeModal">
            <div class="modal">
                <div class="modal-header">
                    <div>
                        <h2>{{ editingId ? 'Edit Employee' : 'Add Employee' }}</h2>
                        <p>Enter the employee information below.</p>
                    </div>

                    <button class="close-btn" @click="closeModal">
                        <X :size="20" />
                    </button>
                </div>

                <form @submit.prevent="saveEmployee">
                    <div class="form-grid">
                        <div class="form-group">
                            <label>Full Name</label>
                            <input v-model="form.name" type="text"
                                placeholder="e.g. Ali Khan" required />
                        </div>

                        <div class="form-group">
                            <label>Email Address</label>
                            <input v-model="form.email" type="email"
                                placeholder="ali@example.com" required />
                        </div>

                        <div class="form-group">
                            <label>Department</label>
                            <select
                                v-model="form.department"
                                required
                                :disabled="departmentsLoading || departments.length === 0"
                            >
                                <option value="" disabled>
                                    {{ departmentsLoading ? 'Loading departments...' : 'Select Department' }}
                                </option>

                                <option
                                    v-for="department in departments"
                                    :key="department.id"
                                    :value="department.name"
                                >
                                    {{ department.name }}
                                </option>
                            </select>
                        </div>

                        <div class="form-group">
                            <label>Monthly Salary (PKR)</label>
                            <input v-model="form.salary" type="number"
                                min="1" step="0.01" placeholder="50000" required />
                        </div>

                        <div class="form-group full-width">
                            <label>Joining Date</label>
                            <input v-model="form.joiningDate" type="date" required />
                        </div>
                    </div>

                    <div v-if="error" class="error-message modal-error">
                        {{ error }}
                    </div>

                    <div class="modal-actions">
                        <button type="button" class="cancel-btn" @click="closeModal">
                            Cancel
                        </button>

                        <button type="submit" class="primary-btn" :disabled="saving">
                            {{ saving ? 'Saving...' : editingId ? 'Update Employee' : 'Save Employee' }}
                        </button>
                    </div>
                </form>
            </div>
        </div>

    </div>
</template>

<style scoped>
.employees-page {
    max-width: 1500px;
    margin: 0 auto;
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
    font-weight: 700;
    margin: 0 0 7px;
}

.page-heading p,
.table-heading p,
.summary-card p {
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
    border: 0;
    border-radius: 8px;
    padding: 11px 17px;
    font-weight: 600;
    font-size: 13px;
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
    background: white;
    border: 1px solid #e9edf4;
    border-radius: 12px;
    padding: 20px;
    width: 250px;
    margin-bottom: 22px;
}

.summary-icon {
    width: 46px;
    height: 46px;
    border-radius: 10px;
    display: grid;
    place-items: center;
    background: #edf2ff;
    color: #315ee7;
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
    flex: 1;
    max-width: 450px;
    background: white;
    border: 1px solid #e5eaf1;
    border-radius: 8px;
    padding: 0 13px;
    color: #8993a5;
}

.search-box input {
    border: 0;
    outline: none;
    width: 100%;
    padding: 12px 0;
    font-size: 13px;
    background: transparent;
}

.department-select {
    border: 1px solid #e5eaf1;
    border-radius: 8px;
    background: white;
    padding: 0 12px;
    color: #475569;
    font-size: 13px;
    outline: none;
}

.refresh-btn,
.view-btn,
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
    font-weight: 700;
    padding: 14px 20px;
}

td {
    padding: 15px 20px;
    border-top: 1px solid #f0f2f6;
    font-size: 12px;
    color: #64748b;
}

.employee-info {
    display: flex;
    align-items: center;
    gap: 11px;
}

.avatar {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    display: grid;
    place-items: center;
    background: #eaf0ff;
    color: #315ee7;
    font-weight: 700;
    font-size: 14px;
}

.employee-info strong,
.employee-info span {
    display: block;
}

.employee-info strong {
    color: #172033;
    font-size: 13px;
    margin-bottom: 4px;
}

.employee-info span {
    color: #8993a5;
    font-size: 11px;
}

.department-badge {
    background: #f0f4ff;
    color: #4263c7;
    border-radius: 20px;
    padding: 5px 10px;
    font-size: 11px;
}

.salary {
    color: #263449;
    font-weight: 600;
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
    background: #edf2ff;
    color: #315ee7;
}

.delete-btn:hover {
    background: #fff0f0;
    color: #dc4545;
}

.loading-state,
.empty-state {
    min-height: 220px;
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

/* Modal */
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
    max-width: 560px;
    background: white;
    border-radius: 14px;
    padding: 25px;
    box-shadow: 0 20px 60px rgba(0, 0, 0, .15);
    max-height: 90vh;
    overflow-y: auto;
}

.modal-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 25px;
}

.modal-header h2 {
    margin: 0 0 6px;
    font-size: 19px;
}

.modal-header p {
    color: #8993a5;
    margin: 0;
    font-size: 12px;
}

.close-btn {
    width: 34px;
    height: 34px;
}

.form-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 18px;
}

.form-group {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.form-group label {
    color: #475569;
    font-size: 12px;
    font-weight: 600;
}

.form-group input,
.form-group select {
    width: 100%;
    border: 1px solid #e1e7ef;
    border-radius: 8px;
    padding: 11px;
    outline: none;
    font-size: 13px;
}

.form-group input:focus,
.form-group select:focus {
    border-color: #315ee7;
    box-shadow: 0 0 0 3px #315ee71a;
}

.full-width {
    grid-column: 1 / -1;
}

.modal-error {
    margin-top: 16px;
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
    font-size: 13px;
}


/* Employee profile view */
.view-btn {
    width: 32px;
    height: 32px;
    display: grid;
    place-items: center;
    border: 1px solid #e5eaf1;
    background: white;
    border-radius: 8px;
    color: #64748b;
    cursor: pointer;
}

.view-btn:hover {
    background: #edf2ff;
    color: #315ee7;
}

.profile-modal {
    max-width: 520px;
}

.profile-content {
    margin-top: 10px;
}

.profile-top {
    display: flex;
    align-items: center;
    gap: 15px;
    padding: 20px;
    background: #f8faff;
    border-radius: 12px;
    margin-bottom: 22px;
}

.profile-avatar {
    width: 58px;
    height: 58px;
    flex-shrink: 0;
    display: grid;
    place-items: center;
    border-radius: 50%;
    background: #eaf0ff;
    color: #315ee7;
    font-size: 23px;
    font-weight: 700;
}

.profile-top h2 {
    font-size: 18px;
    margin: 0 0 6px;
    color: #172033;
}

.profile-top span {
    font-size: 12px;
    color: #8993a5;
}

.profile-details {
    display: grid;
    gap: 18px;
}

.profile-detail {
    display: flex;
    align-items: center;
    gap: 13px;
    color: #315ee7;
}

.profile-detail div {
    display: flex;
    flex-direction: column;
    gap: 5px;
    min-width: 0;
}

.profile-detail span {
    color: #8993a5;
    font-size: 11px;
}

.profile-detail strong {
    color: #263449;
    font-size: 13px;
    overflow-wrap: anywhere;
}

@media (max-width: 700px) {
    .page-heading {
        align-items: flex-start;
        flex-direction: column;
    }

    .summary-card {
        width: 100%;
    }

    .toolbar {
        flex-wrap: wrap;
    }

    .search-box {
        max-width: none;
        flex-basis: 100%;
    }

    .department-select {
        flex: 1;
        min-height: 42px;
    }
}

@media (max-width: 480px) {
    .form-grid {
        grid-template-columns: 1fr;
    }

    .full-width {
        grid-column: auto;
    }

    .modal {
        padding: 19px;
    }
}
</style>
