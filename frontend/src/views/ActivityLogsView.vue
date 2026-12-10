
<script setup>
import { ref, computed, onMounted } from 'vue'
import {
    Activity,
    Search,
    RefreshCw,
    Clock,
    UserRound,
    Filter,
    AlertCircle
} from 'lucide-vue-next'

import api from '../services/api'

const activities = ref([])
const loading = ref(false)
const error = ref('')
const searchQuery = ref('')
const selectedAction = ref('ALL')
const selectedEntity = ref('ALL')

const actions = [
    'ALL',
    'CREATE',
    'UPDATE',
    'DELETE',
    'UPDATE_ROLE',
    'UPDATE_PROFILE',
    'CHANGE_PASSWORD'
]

const entities = ['ALL', 'EMPLOYEE', 'CUSTOMER', 'ORDER', 'USER']

const filteredActivities = computed(() => {
    const query = searchQuery.value.toLowerCase().trim()

    return activities.value.filter(activity => {
        const matchesSearch =
            !query ||
            activity.performedBy?.toLowerCase().includes(query) ||
            activity.description?.toLowerCase().includes(query) ||
            activity.entityType?.toLowerCase().includes(query) ||
            String(activity.entityId ?? '').includes(query)

        const matchesAction =
            selectedAction.value === 'ALL' ||
            activity.action === selectedAction.value

        const matchesEntity =
            selectedEntity.value === 'ALL' ||
            activity.entityType === selectedEntity.value

        return matchesSearch && matchesAction && matchesEntity
    })
})

const totalActivities = computed(() => activities.value.length)

const todayActivities = computed(() => {
    const today = new Date().toDateString()

    return activities.value.filter(activity =>
        new Date(activity.createdAt).toDateString() === today
    ).length
})

const uniqueUsers = computed(() =>
    new Set(activities.value.map(activity => activity.performedBy)).size
)

function getActionClass(action) {
    if (action === 'CREATE') return 'action-create'
    if (action === 'DELETE') return 'action-delete'
    if (action === 'UPDATE_ROLE') return 'action-role'
    if (action === 'CHANGE_PASSWORD') return 'action-password'
    if (action === 'UPDATE_PROFILE') return 'action-profile'
    return 'action-update'
}

function formatDate(date) {
    if (!date) return 'N/A'

    return new Date(date).toLocaleString('en-PK', {
        dateStyle: 'medium',
        timeStyle: 'short'
    })
}

async function fetchActivities() {
    loading.value = true
    error.value = ''

    try {
        const response = await api.get('/activity-logs')
        activities.value = response.data
    } catch (err) {
        error.value =
            err.response?.data?.message ||
            'Failed to load activity logs. Please try again.'
    } finally {
        loading.value = false
    }
}

function resetFilters() {
    searchQuery.value = ''
    selectedAction.value = 'ALL'
    selectedEntity.value = 'ALL'
}

onMounted(fetchActivities)
</script>

<template>
    <div class="activity-page">
        <div class="page-header">
            <div>
                <h1>Activity Logs</h1>
                <p>Monitor actions performed across BusinessPulse.</p>
            </div>

            <button
                class="refresh-btn"
                @click="fetchActivities"
                :disabled="loading"
            >
                <RefreshCw :size="17" :class="{ spinning: loading }" />
                Refresh
            </button>
        </div>

        <!-- Statistics -->
        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-icon blue">
                    <Activity :size="21" />
                </div>
                <div>
                    <span>Total Activities</span>
                    <h2>{{ totalActivities }}</h2>
                </div>
            </div>

            <div class="stat-card">
                <div class="stat-icon green">
                    <Clock :size="21" />
                </div>
                <div>
                    <span>Today's Activities</span>
                    <h2>{{ todayActivities }}</h2>
                </div>
            </div>

            <div class="stat-card">
                <div class="stat-icon purple">
                    <UserRound :size="21" />
                </div>
                <div>
                    <span>Active Users</span>
                    <h2>{{ uniqueUsers }}</h2>
                </div>
            </div>
        </div>

        <!-- Filters -->
        <div class="filters-card">
            <div class="search-box">
                <Search :size="18" />
                <input
                    v-model="searchQuery"
                    type="text"
                    placeholder="Search email, description, entity ID..."
                />
            </div>

            <div class="filter-control">
                <Filter :size="17" />
                <select v-model="selectedAction">
                    <option
                        v-for="action in actions"
                        :key="action"
                        :value="action"
                    >
                        {{ action === 'ALL' ? 'All Actions' : action }}
                    </option>
                </select>
            </div>

            <div class="filter-control">
                <select v-model="selectedEntity">
                    <option
                        v-for="entity in entities"
                        :key="entity"
                        :value="entity"
                    >
                        {{ entity === 'ALL' ? 'All Entities' : entity }}
                    </option>
                </select>
            </div>

            <button class="reset-btn" @click="resetFilters">
                Reset
            </button>
        </div>

        <!-- Error -->
        <div v-if="error" class="error-message">
            <AlertCircle :size="19" />
            {{ error }}

            <button @click="fetchActivities">Retry</button>
        </div>

        <!-- Activity Table -->
        <div class="table-card">
            <div class="table-heading">
                <div>
                    <h3>Recent Activities</h3>
                    <p>{{ filteredActivities.length }} records found</p>
                </div>
            </div>

            <div v-if="loading" class="state-message">
                <RefreshCw class="spinning" :size="25" />
                <p>Loading activities...</p>
            </div>

            <div
                v-else-if="filteredActivities.length === 0"
                class="state-message"
            >
                <Activity :size="35" />
                <h3>No activities found</h3>
                <p>Try changing your search or filters.</p>
            </div>

            <div v-else class="table-wrapper">
                <table>
                    <thead>
                        <tr>
                            <th>Performed By</th>
                            <th>Action</th>
                            <th>Entity</th>
                            <th>Description</th>
                            <th>Date & Time</th>
                        </tr>
                    </thead>

                    <tbody>
                        <tr
                            v-for="activity in filteredActivities"
                            :key="activity.id"
                        >
                            <td>
                                <div class="user-cell">
                                    <div class="user-avatar">
                                        {{ activity.performedBy?.charAt(0).toUpperCase() || '?' }}
                                    </div>
                                    <span>{{ activity.performedBy }}</span>
                                </div>
                            </td>

                            <td>
                                <span
                                    class="action-badge"
                                    :class="getActionClass(activity.action)"
                                >
                                    {{ activity.action }}
                                </span>
                            </td>

                            <td>
                                <div class="entity-cell">
                                    <strong>{{ activity.entityType }}</strong>
                                    <small>ID: {{ activity.entityId ?? 'N/A' }}</small>
                                </div>
                            </td>

                            <td class="description-cell">
                                {{ activity.description }}
                            </td>

                            <td class="date-cell">
                                {{ formatDate(activity.createdAt) }}
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</template>

<style scoped>
.activity-page {
    display: flex;
    flex-direction: column;
    gap: 24px;
    color: var(--text-primary, #1e293b);
}

.page-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

.page-header h1 {
    margin: 0;
    font-size: 26px;
    font-weight: 700;
}

.page-header p,
.table-heading p {
    color: var(--text-secondary, #64748b);
    margin: 7px 0 0;
    font-size: 14px;
}

.refresh-btn,
.reset-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 10px 15px;
    border: 1px solid var(--border-color, #e2e8f0);
    border-radius: 8px;
    background: var(--card-bg, #fff);
    color: var(--text-primary, #334155);
    cursor: pointer;
    font-weight: 600;
}

.refresh-btn:disabled {
    opacity: 0.6;
    cursor: not-allowed;
}

.stats-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 18px;
}

.stat-card {
    display: flex;
    align-items: center;
    gap: 15px;
    padding: 21px;
    background: var(--card-bg, #fff);
    border: 1px solid var(--border-color, #e2e8f0);
    border-radius: 12px;
}

.stat-icon {
    width: 46px;
    height: 46px;
    border-radius: 10px;
    display: grid;
    place-items: center;
}

.stat-icon.blue {
    color: #2563eb;
    background: #dbeafe;
}

.stat-icon.green {
    color: #059669;
    background: #d1fae5;
}

.stat-icon.purple {
    color: #7c3aed;
    background: #ede9fe;
}

.stat-card span {
    font-size: 13px;
    color: var(--text-secondary, #64748b);
}

.stat-card h2 {
    margin: 5px 0 0;
    font-size: 24px;
}

.filters-card {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    padding: 16px;
    background: var(--card-bg, #fff);
    border: 1px solid var(--border-color, #e2e8f0);
    border-radius: 12px;
}

.search-box,
.filter-control {
    display: flex;
    align-items: center;
    gap: 9px;
    padding: 10px 12px;
    border: 1px solid var(--border-color, #e2e8f0);
    border-radius: 8px;
    color: var(--text-secondary, #64748b);
    background: var(--input-bg, #fff);
}

.search-box {
    flex: 1;
    min-width: 220px;
}

.search-box input,
.filter-control select {
    width: 100%;
    border: none;
    outline: none;
    background: transparent;
    color: var(--text-primary, #334155);
    font-size: 13px;
}

.filter-control select {
    min-width: 110px;
    cursor: pointer;
}

.table-card {
    background: var(--card-bg, #fff);
    border: 1px solid var(--border-color, #e2e8f0);
    border-radius: 12px;
    overflow: hidden;
}

.table-heading {
    padding: 20px;
    border-bottom: 1px solid var(--border-color, #e2e8f0);
}

.table-heading h3 {
    margin: 0;
    font-size: 17px;
}

.table-wrapper {
    overflow-x: auto;
}

table {
    width: 100%;
    border-collapse: collapse;
    min-width: 850px;
}

th,
td {
    padding: 15px 18px;
    text-align: left;
    border-bottom: 1px solid var(--border-color, #e2e8f0);
    font-size: 13px;
}

th {
    background: var(--table-header-bg, #f8fafc);
    color: var(--text-secondary, #64748b);
    font-size: 12px;
    font-weight: 600;
}

tbody tr:hover {
    background: var(--hover-bg, #f8fafc);
}

.user-cell {
    display: flex;
    align-items: center;
    gap: 9px;
    white-space: nowrap;
}

.user-avatar {
    width: 31px;
    height: 31px;
    display: grid;
    place-items: center;
    border-radius: 50%;
    background: #e0e7ff;
    color: #4338ca;
    font-weight: 700;
}

.action-badge {
    display: inline-block;
    padding: 5px 9px;
    border-radius: 20px;
    font-size: 11px;
    font-weight: 700;
    white-space: nowrap;
}

.action-create {
    background: #dcfce7;
    color: #15803d;
}

.action-update,
.action-profile {
    background: #dbeafe;
    color: #1d4ed8;
}

.action-delete {
    background: #fee2e2;
    color: #b91c1c;
}

.action-role {
    background: #f3e8ff;
    color: #7e22ce;
}

.action-password {
    background: #ffedd5;
    color: #c2410c;
}

.entity-cell {
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.entity-cell small {
    color: var(--text-secondary, #64748b);
}

.description-cell {
    max-width: 280px;
    line-height: 1.5;
}

.date-cell {
    white-space: nowrap;
    color: var(--text-secondary, #64748b);
}

.state-message {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
    padding: 55px 20px;
    color: var(--text-secondary, #64748b);
}

.state-message h3,
.state-message p {
    margin: 0;
}

.error-message {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    padding: 14px;
    border-radius: 9px;
    background: #fee2e2;
    color: #b91c1c;
}

.error-message button {
    margin-left: auto;
    border: none;
    background: transparent;
    color: inherit;
    font-weight: 700;
    cursor: pointer;
}

.spinning {
    animation: spin 1s linear infinite;
}

@keyframes spin {
    to {
        transform: rotate(360deg);
    }
}

@media (max-width: 768px) {
    .stats-grid {
        grid-template-columns: 1fr;
    }

    .page-header {
        align-items: flex-start;
    }

    .filters-card {
        align-items: stretch;
    }

    .search-box,
    .filter-control {
        width: 100%;
    }
}
</style>
