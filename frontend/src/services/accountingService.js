import api from './api'

const accountingService = {
  getOverview: () => api.get('/accounting/overview'),

  getProfitAndLoss: (params) => api.get('/accounting/profit-loss', { params }),

  getCashFlow: (params) => api.get('/accounting/cash-flow', { params }),

  getReceivables: () => api.get('/accounting/receivables'),

  getPayables: () => api.get('/accounting/payables'),

  getTaxSummary: (params) => api.get('/accounting/tax', { params }),

  paySupplier: (purchaseId, payload) =>
    api.post(`/accounting/purchases/${purchaseId}/payments`, payload),

  refundInvoice: (invoiceId, payload) =>
    api.post(`/accounting/invoices/${invoiceId}/refunds`, payload),

  addTransaction: (payload) => api.post('/accounting/transactions', payload),

  deleteTransaction: (id) => api.delete(`/accounting/transactions/${id}`),
}

export default accountingService
