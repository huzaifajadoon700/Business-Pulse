
import api from './api'

const productCategoryService = {
  getAll: () => api.get('/product-categories'),

  getActive: () => api.get('/product-categories/active'),

  getById: (id) => api.get(`/product-categories/${id}`),

  create: (category) => api.post('/product-categories', category),

  update: (id, category) =>
    api.put(`/product-categories/${id}`, category),

  delete: (id) => api.delete(`/product-categories/${id}`)
}

export default productCategoryService
