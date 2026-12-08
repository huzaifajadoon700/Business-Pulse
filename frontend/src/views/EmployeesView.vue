<script setup>
import { ref, onMounted } from 'vue'
import api from '../services/api'

const employees = ref([])
const loading = ref(false)
const error = ref('')

const fetchEmployees = async () => {
  loading.value = true
  error.value = ''

  try {
    const response = await api.get('/employees')
    employees.value = response.data
  } catch (err) {
    error.value = 'Unable to load employees. Check your backend connection.'
    console.error(err)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchEmployees()
})
</script>

<template>
  <div class="employees-page">
    <div class="page-header">
      <div>
        <h1>Employees</h1>
        <p>Manage your organization's employees.</p>
      </div>

      <button @click="fetchEmployees" class="refresh-button">Refresh</button>
    </div>

    <div class="stats-card">
      <span>Total Employees</span>
      <h2>{{ employees.length }}</h2>
    </div>

    <div v-if="loading" class="message">Loading employees...</div>

    <div v-else-if="error" class="error">
      {{ error }}
    </div>

    <div v-else-if="employees.length === 0" class="message">
      No employees found. Add employees through your API first.
    </div>

    <div v-else class="table-container">
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>Name</th>
            <th>Email</th>
            <th>Department</th>
            <th>Salary</th>
            <th>Joining Date</th>
          </tr>
        </thead>

        <tbody>
          <tr v-for="employee in employees" :key="employee.id">
            <td>{{ employee.id }}</td>
            <td>{{ employee.name }}</td>
            <td>{{ employee.email }}</td>
            <td>{{ employee.department }}</td>
            <td>{{ employee.salary }}</td>
            <td>{{ employee.joiningDate }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.employees-page {
  padding: 30px;
  font-family: Arial, sans-serif;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 25px;
}

h1 {
  margin-bottom: 6px;
}

.page-header p {
  color: #777;
}

.stats-card {
  background: #f1f5f9;
  padding: 20px;
  border-radius: 10px;
  width: 220px;
  margin-bottom: 25px;
}

.stats-card span {
  color: #64748b;
}

.stats-card h2 {
  margin-top: 10px;
  font-size: 28px;
}

.table-container {
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  background: white;
}

th,
td {
  padding: 14px;
  text-align: left;
  border-bottom: 1px solid #e5e7eb;
}

th {
  background: #f8fafc;
}

.refresh-button {
  padding: 10px 18px;
  border: none;
  background: #2563eb;
  color: white;
  border-radius: 6px;
  cursor: pointer;
}

.message {
  padding: 20px;
  color: #64748b;
}

.error {
  padding: 15px;
  color: #dc2626;
}
</style>
