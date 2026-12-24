import api from './api'

const payrollService = {
  getAll(params) {
    return api.get('/payrolls', { params })
  },

  getById(id) {
    return api.get(`/payrolls/${id}`)
  },

  create(data) {
    return api.post('/payrolls', data)
  },

  generate(data) {
    return api.post('/payrolls/generate', data)
  },

  update(id, data) {
    return api.put(`/payrolls/${id}`, data)
  },

  process(id) {
    return api.patch(`/payrolls/${id}/process`)
  },

  reopen(id) {
    return api.patch(`/payrolls/${id}/reopen`)
  },

  addPayment(id, data) {
    return api.post(`/payrolls/${id}/payments`, data)
  },

  remove(id) {
    return api.delete(`/payrolls/${id}`)
  },

  downloadPayslip(id) {
    return api.get(`/payrolls/${id}/payslip`, { responseType: 'blob' })
  },

  getEmployees() {
    return api.get('/employees')
  },
}

export default payrollService
