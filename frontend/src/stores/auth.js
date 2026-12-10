
import { ref, computed } from 'vue'
import { authService } from '../services/auth'

const user = ref(authService.getUser())
const token = ref(localStorage.getItem('token'))

export function useAuth() {
    const isAuthenticated = computed(() => !!token.value)

    function setSession(data) {
        authService.saveSession(data)

        token.value = data.token
        user.value = {
            id: data.id,
            fullName: data.fullName,
            email: data.email,
            role: data.role
        }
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
        setSession,
        logout
    }
}
