
import api from './api'

const invoiceService = {
    getAll() {
        return api.get('/invoices')
    },

    getById(id) {
        return api.get(`/invoices/${id}`)
    },

    create(data) {
        return api.post('/invoices', data)
    },

    addPayment(invoiceId, data) {
        return api.post(`/invoices/${invoiceId}/payments`, data)
    },

    downloadPdf(id) {
        return api.get(`/invoices/${id}/pdf`, {
            responseType: 'blob',
        })
    },

    getSalesOrders() {
        return api.get('/orders')
    },

    getInvoicedSalesOrderIds() {
        return api.get('/invoices/invoiced-order-ids')
    },
}

export default invoiceService
