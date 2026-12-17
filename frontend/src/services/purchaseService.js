import api from './api'

const purchaseService = {
  getAll: () => api.get('/purchases'),

  getById: (id) => api.get(`/purchases/${id}`),

  create: (data) => api.post('/purchases', data),

  receive: (id, data) => api.post(`/purchases/${id}/receive`, data),

  cancel: (id) => api.patch(`/purchases/${id}/cancel`),
}

export default purchaseService
