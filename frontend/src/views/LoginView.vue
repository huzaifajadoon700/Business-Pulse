<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, RouterLink } from 'vue-router'
import { LockKeyhole, Mail, LogIn } from 'lucide-vue-next'
import api from '../services/api'
import { useAuth } from '../stores/auth'

const { setSession } = useAuth()
const router = useRouter()

const email = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')
const registrationOpen = ref(false)

onMounted(async () => {
  try {
    const response = await api.get('/auth/registration-open')
    registrationOpen.value = response.data.open
  } catch {
    // Signing in still works; the sign-up link just stays hidden
  }
})

async function handleLogin() {
  error.value = ''

  if (!email.value.trim() || !password.value) {
    error.value = 'Please enter your email and password.'
    return
  }

  loading.value = true

  try {
    const response = await api.post('/auth/login', {
      email: email.value.trim(),
      password: password.value,
    })

    setSession(response.data)

    router.push('/')
  } catch (err) {
    error.value = err.response?.data?.message || 'Login failed. Please check your credentials.'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <div class="logo">
        <div class="logo-icon">
          <LockKeyhole :size="26" />
        </div>

        <h1>BusinessPulse</h1>
        <p>Sign in to your account</p>
      </div>

      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label>Email Address</label>

          <div class="input-wrapper">
            <Mail :size="18" />

            <input
              v-model="email"
              type="email"
              placeholder="Enter your email"
              autocomplete="email"
            />
          </div>
        </div>

        <div class="form-group">
          <label>Password</label>

          <div class="input-wrapper">
            <LockKeyhole :size="18" />

            <input
              v-model="password"
              type="password"
              placeholder="Enter your password"
              autocomplete="current-password"
            />
          </div>
        </div>

        <p v-if="error" class="error-message">
          {{ error }}
        </p>

        <button type="submit" :disabled="loading">
          <LogIn :size="18" />
          {{ loading ? 'Signing in...' : 'Sign In' }}
        </button>
      </form>

      <p v-if="registrationOpen" class="footer-text">
        First time here?
        <RouterLink to="/register">Create the admin account</RouterLink>
      </p>
      <p v-else class="footer-text">Need an account? Ask your administrator.</p>

      <p class="footer-text secondary-footer">BusinessPulse Management System</p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f3f5f9;
  padding: 20px;
}

.login-card {
  width: 100%;
  max-width: 420px;
  background: white;
  padding: 38px;
  border-radius: 14px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.07);
}

.logo {
  text-align: center;
  margin-bottom: 32px;
}

.logo-icon {
  width: 55px;
  height: 55px;
  margin: 0 auto 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e9efff;
  color: #3157c8;
  border-radius: 14px;
}

.logo h1 {
  font-size: 25px;
  color: #172033;
  margin-bottom: 7px;
}

.logo p {
  color: #788196;
  font-size: 14px;
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #344054;
  margin-bottom: 8px;
}

.input-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
  border: 1px solid #dce1ea;
  border-radius: 8px;
  padding: 0 12px;
  color: #8992a5;
}

.input-wrapper:focus-within {
  border-color: #3157c8;
}

.input-wrapper input {
  width: 100%;
  padding: 12px 0;
  border: none;
  outline: none;
  font-size: 14px;
  background: transparent;
}

button {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  padding: 13px;
  background: #3157c8;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
}

button:hover {
  background: #2546a9;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.error-message {
  color: #d92d20;
  font-size: 13px;
  margin-bottom: 15px;
}

.footer-text {
  text-align: center;
  color: #788196;
  font-size: 13px;
  margin-top: 25px;
}

.footer-text a {
  color: #3157c8;
  font-weight: 600;
  text-decoration: none;
}

.footer-text a:hover {
  text-decoration: underline;
}

.secondary-footer {
  color: #98a1b2;
  font-size: 12px;
  margin-top: 12px;
}
</style>
