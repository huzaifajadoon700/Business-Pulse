import api from './api'

const expenseService = {
  getAll: () => api.get('/expenses'),

  getActive: () => api.get('/expenses/active'),

  getById: (id) => api.get(`/expenses/${id}`),

  getByCategory: (categoryId) => api.get(`/expenses/category/${categoryId}`),

  create: (expense) => api.post('/expenses', expense),

  update: (id, expense) => api.put(`/expenses/${id}`, expense),

  deactivate: (id) => api.patch(`/expenses/${id}/deactivate`),

  activate: (id) => api.patch(`/expenses/${id}/activate`),
}

export default expenseService
