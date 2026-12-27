<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, RouterLink } from 'vue-router'
import { UserRound, Mail, LockKeyhole, UserPlus } from 'lucide-vue-next'
import api from '../services/api'
import { useAuth } from '../stores/auth'

const { setSession } = useAuth()
const router = useRouter()

const fullName = ref('')
const email = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

onMounted(async () => {
  try {
    const response = await api.get('/auth/registration-open')
    if (!response.data.open) router.replace('/login')
  } catch {
    // The backend refuses a closed registration anyway
  }
})

async function handleRegister() {
  error.value = ''

  if (!fullName.value.trim() || !email.value.trim() || !password.value) {
    error.value = 'Please complete all fields.'
    return
  }

  if (password.value.length < 8) {
    error.value = 'Password must contain at least 8 characters.'
    return
  }

  loading.value = true

  try {
    const response = await api.post('/auth/register', {
      fullName: fullName.value.trim(),
      email: email.value.trim(),
      password: password.value,
    })

    setSession(response.data)

    router.push('/')
  } catch (err) {
    error.value = err.response?.data?.message || 'Registration failed. Please try again.'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-heading">
        <div class="auth-icon">
          <UserPlus :size="26" />
        </div>

        <h1>Create Admin Account</h1>
        <p>Set up the first BusinessPulse account</p>
      </div>

      <form @submit.prevent="handleRegister">
        <div class="form-group">
          <label>Full Name</label>

          <div class="input-wrapper">
            <UserRound :size="18" />

            <input
              v-model="fullName"
              type="text"
              placeholder="Your full name"
              autocomplete="name"
            />
          </div>
        </div>

        <div class="form-group">
          <label>Email Address</label>

          <div class="input-wrapper">
            <Mail :size="18" />

            <input v-model="email" type="email" placeholder="Your email" autocomplete="email" />
          </div>
        </div>

        <div class="form-group">
          <label>Password</label>

          <div class="input-wrapper">
            <LockKeyhole :size="18" />

            <input
              v-model="password"
              type="password"
              placeholder="At least 8 characters"
              autocomplete="new-password"
            />
          </div>
        </div>

        <p v-if="error" class="error-message">
          {{ error }}
        </p>

        <button type="submit" :disabled="loading">
          <UserPlus :size="18" />
          {{ loading ? 'Creating account...' : 'Create Account' }}
        </button>
      </form>

      <p class="auth-footer">
        Already have an account?
        <RouterLink to="/login">Sign in</RouterLink>
      </p>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
  background: #f3f5f9;
}

.auth-card {
  width: 100%;
  max-width: 430px;
  padding: 38px;
  background: white;
  border-radius: 14px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.07);
}

.auth-heading {
  text-align: center;
  margin-bottom: 30px;
}

.auth-icon {
  width: 55px;
  height: 55px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 14px;
  color: #3157c8;
  background: #e9efff;
  border-radius: 14px;
}

.auth-heading h1 {
  color: #172033;
  font-size: 25px;
  margin-bottom: 7px;
}

.auth-heading p,
.auth-footer {
  color: #788196;
  font-size: 14px;
}

.form-group {
  margin-bottom: 19px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  color: #344054;
  font-size: 14px;
  font-weight: 600;
}

.input-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 12px;
  border: 1px solid #dce1ea;
  border-radius: 8px;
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
}

button {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  padding: 13px;
  color: white;
  background: #3157c8;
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

.auth-footer {
  text-align: center;
  margin-top: 24px;
}

.auth-footer a {
  color: #3157c8;
  font-weight: 600;
  text-decoration: none;
}

.auth-footer a:hover {
  text-decoration: underline;
}
</style>
