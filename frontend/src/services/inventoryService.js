import api from './api'

const inventoryService = {
  adjustStock: (payload) => api.post('/inventory/adjustments', payload),

  getProductHistory: (productId) => api.get(`/inventory/products/${productId}/history`),

  getAllHistory: () => api.get('/inventory/history'),

  updateReorderSettings: (productId, payload) =>
    api.put(`/inventory/products/${productId}/reorder-settings`, payload),

  updateCost: (productId, payload) => api.put(`/inventory/products/${productId}/cost`, payload),

  getValuation: () => api.get('/inventory/valuation'),

  getMovementReport: (params) => api.get('/inventory/movements', { params }),

  getAdjustmentAudit: (params) => api.get('/inventory/adjustments/audit', { params }),

  getReorderSuggestions: () => api.get('/inventory/reorder-suggestions'),

  getAnalytics: (days) => api.get('/inventory/analytics', { params: { days } }),

  // report is "valuation" or "movements"
  exportReport: (report, params) =>
    api.get(`/inventory/${report}/export`, { params, responseType: 'blob' }),
}

export default inventoryService
