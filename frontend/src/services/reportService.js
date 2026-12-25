import api from './api'

const reportService = {
  getTable: (type, params) => api.get(`/reports/${type}/table`, { params }),

  // format is "csv" or "pdf"
  exportTable: (type, params) =>
    api.get(`/reports/${type}/export`, { params, responseType: 'blob' }),
}

export default reportService
