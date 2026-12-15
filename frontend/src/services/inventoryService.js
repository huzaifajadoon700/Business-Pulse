import api from './api'

const inventoryService = {
  adjustStock: (payload) => api.post('/inventory/adjustments', payload),

  getProductHistory: (productId) => api.get(`/inventory/products/${productId}/history`),

  getAllHistory: () => api.get('/inventory/history'),
}

export default inventoryService
