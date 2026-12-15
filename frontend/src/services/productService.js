
import api from './api'

const productService = {
    getAll() {
        return api.get('/products')
    },

    getActive() {
        return api.get('/products/active')
    },

    getById(id) {
        return api.get(`/products/${id}`)
    },

    getBySku(sku) {
        return api.get(`/products/sku/${encodeURIComponent(sku)}`)
    },

    create(product) {
        return api.post('/products', product)
    },

    update(id, product) {
        return api.put(`/products/${id}`, product)
    },

    delete(id) {
        return api.delete(`/products/${id}`)
    },

    search(name) {
        return api.get('/products/search', {
            params: { name },
        })
    },

    getByCategory(category) {
        return api.get(`/products/category/${encodeURIComponent(category)}`)
    },

    getLowStock() {
        return api.get('/products/low-stock')
    },
}

export default productService
