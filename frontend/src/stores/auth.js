import { ref, computed } from 'vue'
import { authService } from '../services/auth'

const user = ref(authService.getUser())
const token = ref(localStorage.getItem('token'))

export function useAuth() {
  const isAuthenticated = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.role?.toUpperCase() === 'ADMIN')

  function setSession(data) {
    authService.saveSession(data)
    token.value = data.token

    user.value = {
      id: data.id,
      fullName: data.fullName,
      email: data.email,
      role: data.role,
    }
  }

  function updateUser(updatedData) {
    user.value = {
      ...user.value,
      ...updatedData,
    }

    localStorage.setItem('user', JSON.stringify(user.value))
  }

  function logout() {
    authService.logout()
    token.value = null
    user.value = null
  }

  return {
    user,
    token,
    isAuthenticated,
    isAdmin,
    setSession,
    updateUser,
    logout,
  }
}
