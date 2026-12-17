import api from './api'

const supplierService = {
  getAll: () => api.get('/suppliers'),
  getActive: () => api.get('/suppliers/active'),
  getById: (id) => api.get(`/suppliers/${id}`),
  create: (data) => api.post('/suppliers', data),
  update: (id, data) => api.put(`/suppliers/${id}`, data),
  deactivate: (id) => api.patch(`/suppliers/${id}/deactivate`),
  activate: (id) => api.patch(`/suppliers/${id}/activate`),
}

export default supplierService
