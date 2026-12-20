import api from './api'

const expenseCategoryService = {
  getAll: () => api.get('/expense-categories'),

  getActive: () => api.get('/expense-categories/active'),

  getById: (id) => api.get(`/expense-categories/${id}`),

  create: (category) => api.post('/expense-categories', category),

  update: (id, category) => api.put(`/expense-categories/${id}`, category),

  deactivate: (id) => api.patch(`/expense-categories/${id}/deactivate`),

  activate: (id) => api.patch(`/expense-categories/${id}/activate`),
}

export default expenseCategoryService
