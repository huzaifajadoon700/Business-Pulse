
<script setup>
import SortHeader from '../components/table/SortHeader.vue'
import TablePager from '../components/table/TablePager.vue'
import { useTable } from '../composables/useTable'
import { ref, computed, onMounted } from 'vue'
import {
    Users,
    Search,
    RefreshCw,
    Trash2,
    UserPlus,
    ShieldCheck,
    UserRound,
    AlertCircle
} from 'lucide-vue-next'

import api from '../services/api'
import { useAuth } from '../stores/auth'

const { user: currentUser } = useAuth()

const users = ref([])
const loading = ref(false)
const error = ref('')
const success = ref('')
const searchQuery = ref('')
const updatingId = ref(null)
const deletingId = ref(null)
const emptyUser = () => ({ fullName: '', email: '', password: '' })
const showAddForm = ref(false)
const newUser = ref(emptyUser())
const creating = ref(false)
const createError = ref('')

function openAddForm() {
    newUser.value = emptyUser()
    createError.value = ''
    showAddForm.value = true
}

async function createUser() {
    createError.value = ''
    success.value = ''
    creating.value = true

    try {
        const response = await api.post('/users', newUser.value)

        users.value.push({ ...response.data, selectedRole: response.data.role })
        success.value = `${response.data.fullName} was added.`
        showAddForm.value = false
    } catch (err) {
        const data = err.response?.data
        createError.value = Object.values(data?.fieldErrors || {}).join(' ') ||
            data?.message ||
            'Unable to add user.'
    } finally {
        creating.value = false
    }
}

const filteredUsers = computed(() => {
    const query = searchQuery.value.toLowerCase().trim()

    if (!query) return users.value

    return users.value.filter(user =>
        user.fullName?.toLowerCase().includes(query) ||
        user.email?.toLowerCase().includes(query) ||
        user.role?.toLowerCase().includes(query)
    )
})

const adminCount = computed(() =>
    users.value.filter(user => user.role?.toUpperCase() === 'ADMIN').length
)

const userCount = computed(() =>
    users.value.filter(user => user.role?.toUpperCase() === 'USER').length
)

async function fetchUsers() {
    loading.value = true
    error.value = ''

    try {
        const response = await api.get('/users')
        users.value = response.data.map(user => ({
            ...user,
            selectedRole: user.role
        }))
    } catch (err) {
        error.value = err.response?.data?.message ||
            'Unable to load users. Please try again.'
    } finally {
        loading.value = false
    }
}

async function updateRole(user) {
    if (user.selectedRole === user.role) return

    error.value = ''
    success.value = ''
    updatingId.value = user.id

    try {
        const response = await api.put(`/users/${user.id}/role`, {
            role: user.selectedRole
        })

        user.role = response.data.role
        user.selectedRole = response.data.role

        success.value = `${user.fullName}'s role updated successfully.`
    } catch (err) {
        user.selectedRole = user.role
        error.value = err.response?.data?.message ||
            'Unable to update user role.'
    } finally {
        updatingId.value = null
    }
}

async function deleteUser(user) {
    const confirmed = window.confirm(
        `Are you sure you want to delete ${user.fullName}? This action cannot be undone.`
    )

    if (!confirmed) return

    error.value = ''
    success.value = ''
    deletingId.value = user.id

    try {
        await api.delete(`/users/${user.id}`)

        users.value = users.value.filter(item => item.id !== user.id)

        success.value = `${user.fullName} was deleted successfully.`
    } catch (err) {
        error.value = err.response?.data?.message ||
            'Unable to delete user.'
    } finally {
        deletingId.value = null
    }
}

function formatDate(date) {
    if (!date) return '—'

    return new Date(date).toLocaleDateString('en-GB', {
        day: '2-digit',
        month: 'short',
        year: 'numeric'
    })
}

onMounted(fetchUsers)

const paging = useTable(filteredUsers, {
  name: 'fullName',
  email: 'email',
  role: 'role',
  joined: 'createdAt',
})
</script>

<template>
    <div class="users-page">

        <div class="page-heading">
            <div>
                <h1>User Management</h1>
                <p>Manage registered users and their permissions.</p>
            </div>

            <div class="heading-actions">
                <button class="refresh-btn" @click="fetchUsers" :disabled="loading">
                    <RefreshCw :size="17" :class="{ spinning: loading }" />
                    Refresh
                </button>
                <button class="add-btn" @click="openAddForm">
                    <UserPlus :size="17" />
                    Add User
                </button>
            </div>
        </div>

        <div v-if="showAddForm" class="modal-backdrop" @click.self="showAddForm = false">
            <form class="modal" @submit.prevent="createUser">
                <h2>Add User</h2>
                <p>The new account starts as a regular user.</p>

                <label for="new-user-name">Full name</label>
                <input id="new-user-name" v-model="newUser.fullName" required maxlength="100" autocomplete="off" />

                <label for="new-user-email">Email</label>
                <input id="new-user-email" v-model="newUser.email" type="email" required autocomplete="off" />

                <label for="new-user-password">Temporary password</label>
                <input
                    id="new-user-password"
                    v-model="newUser.password"
                    type="password"
                    required
                    minlength="8"
                    maxlength="72"
                    autocomplete="new-password"
                />

                <div v-if="createError" class="message error-message">{{ createError }}</div>

                <div class="modal-actions">
                    <button type="button" class="refresh-btn" @click="showAddForm = false">Cancel</button>
                    <button type="submit" class="add-btn" :disabled="creating">
                        {{ creating ? 'Adding...' : 'Add User' }}
                    </button>
                </div>
            </form>
        </div>

        <!-- Statistics -->
        <div class="stats-grid">

            <div class="stat-card">
                <div class="stat-icon blue">
                    <Users :size="22" />
                </div>
                <div>
                    <p>Total Users</p>
                    <h2>{{ users.length }}</h2>
                </div>
            </div>

            <div class="stat-card">
                <div class="stat-icon purple">
                    <ShieldCheck :size="22" />
                </div>
                <div>
                    <p>Administrators</p>
                    <h2>{{ adminCount }}</h2>
                </div>
            </div>

            <div class="stat-card">
                <div class="stat-icon green">
                    <UserRound :size="22" />
                </div>
                <div>
                    <p>Regular Users</p>
                    <h2>{{ userCount }}</h2>
                </div>
            </div>

        </div>

        <!-- Notifications -->
        <div v-if="error" class="message error-message">
            <AlertCircle :size="18" />
            {{ error }}
        </div>

        <div v-if="success" class="message success-message">
            {{ success }}
        </div>

        <!-- Users Table -->
        <div class="users-card">

            <div class="table-toolbar">
                <div>
                    <h2>Registered Users</h2>
                    <p>View and manage all accounts.</p>
                </div>

                <div class="search-box">
                    <Search :size="17" />
                    <input
                        v-model="searchQuery"
                        type="text"
                        placeholder="Search users..."
                    />
                </div>
            </div>

            <div class="table-wrapper">

                <table>
                    <thead>
                        <tr>
                            <SortHeader :table="paging" column="name">User</SortHeader>
                            <SortHeader :table="paging" column="email">Email</SortHeader>
                            <SortHeader :table="paging" column="role">Role</SortHeader>
                            <SortHeader :table="paging" column="joined">Joined</SortHeader>
                            <th>Actions</th>
                        </tr>
                    </thead>

                    <tbody>

                        <tr v-if="loading">
                            <td colspan="5" class="empty-state">
                                Loading users...
                            </td>
                        </tr>

                        <tr v-else-if="filteredUsers.length === 0">
                            <td colspan="5" class="empty-state">
                                No users found.
                            </td>
                        </tr>

                        <tr v-for="item in paging.rows" :key="item.id">
                            <td>
                                <div class="user-info">
                                    <div class="avatar">
                                        {{ item.fullName?.charAt(0)?.toUpperCase() || 'U' }}
                                    </div>
                                    <span>{{ item.fullName }}</span>
                                </div>
                            </td>

                            <td>{{ item.email }}</td>

                            <td>
                                <div class="role-control">
                                    <select
                                        v-model="item.selectedRole"
                                        :disabled="item.id === currentUser?.id"
                                        :class="item.role.toLowerCase()"
                                    >
                                        <option value="USER">USER</option>
                                        <option value="ADMIN">ADMIN</option>
                                    </select>

                                    <button
                                        v-if="item.selectedRole !== item.role"
                                        class="save-role-btn"
                                        @click="updateRole(item)"
                                        :disabled="updatingId === item.id"
                                    >
                                        {{ updatingId === item.id ? 'Saving...' : 'Save' }}
                                    </button>
                                </div>
                            </td>

                            <td>{{ formatDate(item.createdAt) }}</td>

                            <td>
                                <button
                                    class="delete-btn"
                                    title="Delete user"
                                    :disabled="
                                        item.id === currentUser?.id ||
                                        deletingId === item.id
                                    "
                                    @click="deleteUser(item)"
                                >
                                    <Trash2 :size="17" />
                                </button>
                            </td>
                        </tr>

                    </tbody>
                </table>

            </div>

            <TablePager :table="paging" />

            <div class="table-footer">
                {{ filteredUsers.length }} of {{ users.length }} users match
            </div>

        </div>

    </div>
</template>

<style scoped>
.users-page {
    display: flex;
    flex-direction: column;
    gap: 24px;
}

.page-heading {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 16px;
}

.page-heading h1 {
    font-size: 25px;
    font-weight: 700;
    color: #0f172a;
}

.page-heading p,
.table-toolbar p {
    color: #64748b;
    font-size: 13px;
    margin-top: 6px;
}

.refresh-btn {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 15px;
    background: white;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    color: #334155;
    cursor: pointer;
}

.refresh-btn:disabled {
    opacity: 0.6;
    cursor: not-allowed;
}

.heading-actions,
.modal-actions {
    display: flex;
    gap: 10px;
}

.add-btn {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 15px;
    background: #2563eb;
    border: none;
    border-radius: 8px;
    color: white;
    cursor: pointer;
}

.add-btn:disabled {
    opacity: 0.6;
    cursor: not-allowed;
}

.modal-backdrop {
    position: fixed;
    inset: 0;
    z-index: 100;
    display: grid;
    place-items: center;
    padding: 16px;
    background: rgba(15, 23, 42, 0.45);
}

.modal {
    width: 100%;
    max-width: 400px;
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 24px;
    background: white;
    border-radius: 12px;
}

.modal p,
.modal label {
    color: #64748b;
    font-size: 13px;
}

.modal input {
    padding: 10px 12px;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
}

.modal-actions {
    justify-content: flex-end;
    margin-top: 8px;
}

.spinning {
    animation: spin 1s linear infinite;
}

@keyframes spin {
    to { transform: rotate(360deg); }
}

.stats-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 18px;
}

.stat-card {
    display: flex;
    align-items: center;
    gap: 15px;
    padding: 20px;
    background: white;
    border: 1px solid #e2e8f0;
    border-radius: 12px;
}

.stat-icon {
    width: 45px;
    height: 45px;
    border-radius: 10px;
    display: grid;
    place-items: center;
}

.stat-icon.blue {
    background: #eff6ff;
    color: #2563eb;
}

.stat-icon.purple {
    background: #f5f3ff;
    color: #7c3aed;
}

.stat-icon.green {
    background: #ecfdf5;
    color: #059669;
}

.stat-card p {
    font-size: 13px;
    color: #64748b;
}

.stat-card h2 {
    font-size: 23px;
    margin-top: 4px;
    color: #0f172a;
}

.users-card {
    background: white;
    border: 1px solid #e2e8f0;
    border-radius: 12px;
    overflow: hidden;
}

.table-toolbar {
    padding: 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 15px;
    border-bottom: 1px solid #e2e8f0;
}

.table-toolbar h2 {
    font-size: 17px;
    color: #0f172a;
}

.search-box {
    display: flex;
    align-items: center;
    gap: 9px;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 9px 12px;
    color: #94a3b8;
    width: 250px;
}

.search-box input {
    border: none;
    outline: none;
    width: 100%;
    font-size: 13px;
}

.table-wrapper {
    overflow-x: auto;
}

table {
    width: 100%;
    border-collapse: collapse;
    min-width: 750px;
}

th, td {
    padding: 15px 20px;
    text-align: left;
    border-bottom: 1px solid #f1f5f9;
    font-size: 13px;
}

th {
    background: #f8fafc;
    color: #64748b;
    font-weight: 600;
}

td {
    color: #475569;
}

.user-info {
    display: flex;
    align-items: center;
    gap: 10px;
    color: #0f172a;
    font-weight: 600;
}

.avatar {
    width: 34px;
    height: 34px;
    border-radius: 50%;
    display: grid;
    place-items: center;
    background: #eff6ff;
    color: #2563eb;
    font-weight: 700;
}

.role-control {
    display: flex;
    align-items: center;
    gap: 8px;
}

.role-control select {
    padding: 6px 8px;
    border: 1px solid #e2e8f0;
    border-radius: 6px;
    font-size: 11px;
    font-weight: 700;
    cursor: pointer;
}

.role-control select.admin {
    color: #7c3aed;
    background: #f5f3ff;
}

.role-control select.user {
    color: #2563eb;
    background: #eff6ff;
}

.save-role-btn {
    border: none;
    border-radius: 6px;
    padding: 7px 10px;
    background: #2563eb;
    color: white;
    font-size: 11px;
    cursor: pointer;
}

.save-role-btn:disabled {
    opacity: 0.6;
}

.delete-btn {
    display: grid;
    place-items: center;
    width: 33px;
    height: 33px;
    border: none;
    border-radius: 7px;
    background: #fef2f2;
    color: #dc2626;
    cursor: pointer;
}

.delete-btn:disabled {
    opacity: 0.35;
    cursor: not-allowed;
}

.empty-state {
    text-align: center;
    padding: 35px;
    color: #94a3b8;
}

.table-footer {
    padding: 14px 20px;
    color: #64748b;
    font-size: 12px;
}

.message {
    padding: 12px 15px;
    border-radius: 8px;
    font-size: 13px;
    display: flex;
    align-items: center;
    gap: 9px;
}

.error-message {
    background: #fef2f2;
    color: #b91c1c;
}

.success-message {
    background: #ecfdf5;
    color: #047857;
}

@media (max-width: 768px) {
    .stats-grid {
        grid-template-columns: 1fr;
    }

    .page-heading,
    .table-toolbar {
        align-items: flex-start;
        flex-direction: column;
    }

    .search-box {
        width: 100%;
    }
}
</style>