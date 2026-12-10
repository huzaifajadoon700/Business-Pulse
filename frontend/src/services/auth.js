import api from './api'

export const authService = {
  async login(credentials) {
    const response = await api.post('/auth/login', credentials)
    this.saveSession(response.data)
    return response.data
  },

  async register(userData) {
    const response = await api.post('/auth/register', userData)
    this.saveSession(response.data)
    return response.data
  },

  saveSession(data) {
    localStorage.setItem('token', data.token)

    localStorage.setItem(
      'user',
      JSON.stringify({
        id: data.id,
        fullName: data.fullName,
        email: data.email,
        role: data.role,
      }),
    )
  },

  logout() {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  },

  getUser() {
    try {
      const user = localStorage.getItem('user')
      return user ? JSON.parse(user) : null
    } catch {
      return null
    }
  },

  isAuthenticated() {
    return !!localStorage.getItem('token')
  },
}
