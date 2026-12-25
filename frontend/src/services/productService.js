
import api from './api'

const productService = {
    getAll: () => api.get('/products'),

    getActive: () => api.get('/products/active'),

    getById: (id) => api.get(`/products/${id}`),

    getBySku: (sku) =>
        api.get(`/products/sku/${encodeURIComponent(sku)}`),

    create: (product) => api.post('/products', product),

    update: (id, product) =>
        api.put(`/products/${id}`, product),

    delete: (id) => api.delete(`/products/${id}`),

    search: (name) =>
        api.get('/products/search', { params: { name } }),

    getByCategory: (categoryId) =>
        api.get(`/products/category/${categoryId}`),

    getLowStock: () => api.get('/products/low-stock'),

    getImage: (id) => api.get(`/products/${id}/image`, { responseType: 'blob' }),

    uploadImage: (id, file) => {
        const data = new FormData()
        data.append('file', file)

        // Without this header the file would be sent as JSON
        return api.put(`/products/${id}/image`, data, {
            headers: { 'Content-Type': 'multipart/form-data' }
        })
    },

    deleteImage: (id) => api.delete(`/products/${id}/image`)
}

export default productService
