<script setup>
import { ref, onMounted } from 'vue'
import { User, Lock, Save, RefreshCw } from 'lucide-vue-next'
import api from '../services/api'
import { useAuth } from '../stores/auth'

const { updateUser } = useAuth()
const profile = ref({
  fullName: '',
  email: '',
  role: '',
})

const passwordForm = ref({
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const profileLoading = ref(false)
const passwordLoading = ref(false)

const profileError = ref('')
const profileSuccess = ref('')
const passwordError = ref('')
const passwordSuccess = ref('')

async function fetchProfile() {
  profileLoading.value = true
  profileError.value = ''

  try {
    const response = await api.get('/account/me')

    profile.value = {
      fullName: response.data.fullName || '',
      email: response.data.email || '',
      role: response.data.role || '',
    }
  } catch (error) {
    profileError.value = error.response?.data?.message || 'Failed to load your profile.'
  } finally {
    profileLoading.value = false
  }
}

async function updateProfile() {
  profileError.value = ''
  profileSuccess.value = ''

  if (!profile.value.fullName.trim()) {
    profileError.value = 'Full name is required.'
    return
  }

  profileLoading.value = true

  try {
    const response = await api.put('/account/me/profile', {
      fullName: profile.value.fullName.trim(),
    })

    profile.value.fullName = response.data.fullName

    updateUser({
      fullName: response.data.fullName,
    })

    profileSuccess.value = 'Profile updated successfully.'
  } catch (error) {
    profileError.value = error.response?.data?.message || 'Failed to update profile.'
  } finally {
    profileLoading.value = false
  }
}

async function changePassword() {
  passwordError.value = ''
  passwordSuccess.value = ''

  if (passwordForm.value.newPassword.length < 8) {
    passwordError.value = 'New password must be at least 8 characters.'
    return
  }

  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    passwordError.value = 'New password and confirmation do not match.'
    return
  }

  passwordLoading.value = true

  try {
    await api.put('/account/me/password', {
      currentPassword: passwordForm.value.currentPassword,
      newPassword: passwordForm.value.newPassword,
    })

    passwordSuccess.value = 'Password changed successfully.'

    passwordForm.value = {
      currentPassword: '',
      newPassword: '',
      confirmPassword: '',
    }
  } catch (error) {
    passwordError.value = error.response?.data?.message || 'Failed to change password.'
  } finally {
    passwordLoading.value = false
  }
}

onMounted(fetchProfile)
</script>

<template>
  <div class="settings-page">
    <div class="page-heading">
      <div>
        <h1>Account Settings</h1>
        <p>Manage your personal information and account security.</p>
      </div>
    </div>

    <!-- Profile Settings -->
    <section class="settings-card">
      <div class="card-heading">
        <div class="heading-icon">
          <User :size="20" />
        </div>

        <div>
          <h2>Profile Information</h2>
          <p>Update your personal account information.</p>
        </div>
      </div>

      <div v-if="profileError" class="alert alert-error">
        {{ profileError }}
      </div>

      <div v-if="profileSuccess" class="alert alert-success">
        {{ profileSuccess }}
      </div>

      <form @submit.prevent="updateProfile">
        <div class="form-group">
          <label for="fullName">Full Name</label>
          <input
            id="fullName"
            v-model="profile.fullName"
            type="text"
            placeholder="Enter your full name"
            maxlength="100"
            required
          />
        </div>

        <div class="form-row">
          <div class="form-group">
            <label for="email">Email Address</label>
            <input id="email" :value="profile.email" type="email" disabled />
            <small>Email address cannot be changed.</small>
          </div>

          <div class="form-group">
            <label for="role">Account Role</label>
            <input id="role" :value="profile.role" type="text" disabled />
          </div>
        </div>

        <button type="submit" class="primary-button" :disabled="profileLoading">
          <RefreshCw v-if="profileLoading" :size="17" class="spin" />
          <Save v-else :size="17" />

          {{ profileLoading ? 'Saving...' : 'Save Changes' }}
        </button>
      </form>
    </section>

    <!-- Password Settings -->
    <section class="settings-card">
      <div class="card-heading">
        <div class="heading-icon">
          <Lock :size="20" />
        </div>

        <div>
          <h2>Change Password</h2>
          <p>Choose a strong password to protect your account.</p>
        </div>
      </div>

      <div v-if="passwordError" class="alert alert-error">
        {{ passwordError }}
      </div>

      <div v-if="passwordSuccess" class="alert alert-success">
        {{ passwordSuccess }}
      </div>

      <form @submit.prevent="changePassword">
        <div class="form-group">
          <label for="currentPassword">Current Password</label>
          <input
            id="currentPassword"
            v-model="passwordForm.currentPassword"
            type="password"
            placeholder="Enter your current password"
            autocomplete="current-password"
            required
          />
        </div>

        <div class="form-row">
          <div class="form-group">
            <label for="newPassword">New Password</label>
            <input
              id="newPassword"
              v-model="passwordForm.newPassword"
              type="password"
              placeholder="Enter new password"
              minlength="8"
              maxlength="100"
              autocomplete="new-password"
              required
            />
          </div>

          <div class="form-group">
            <label for="confirmPassword"> Confirm New Password </label>
            <input
              id="confirmPassword"
              v-model="passwordForm.confirmPassword"
              type="password"
              placeholder="Confirm new password"
              autocomplete="new-password"
              required
            />
          </div>
        </div>

        <p class="password-hint">Your new password must contain at least 8 characters.</p>

        <button type="submit" class="primary-button" :disabled="passwordLoading">
          <RefreshCw v-if="passwordLoading" :size="17" class="spin" />
          <Lock v-else :size="17" />

          {{ passwordLoading ? 'Updating...' : 'Change Password' }}
        </button>
      </form>
    </section>
  </div>
</template>

<style scoped>
.settings-page {
  max-width: 1000px;
  margin: 0 auto;
  padding-bottom: 30px;
}

.page-heading {
  margin-bottom: 25px;
}

.page-heading h1 {
  font-size: 26px;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 7px;
}

.page-heading p {
  color: #64748b;
  font-size: 14px;
  margin: 0;
}

.settings-card {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 25px;
  margin-bottom: 22px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.03);
}

.card-heading {
  display: flex;
  align-items: center;
  gap: 13px;
  margin-bottom: 25px;
}

.heading-icon {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  background: #eff6ff;
  color: #2563eb;
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-heading h2 {
  font-size: 17px;
  font-weight: 650;
  color: #1e293b;
  margin: 0 0 5px;
}

.card-heading p {
  font-size: 13px;
  color: #64748b;
  margin: 0;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 20px;
}

.form-group label {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
}

.form-group input {
  width: 100%;
  box-sizing: border-box;
  padding: 11px 13px;
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  outline: none;
  font-size: 14px;
  color: #1e293b;
  transition: border-color 0.2s;
}

.form-group input:focus {
  border-color: #2563eb;
}

.form-group input:disabled {
  background: #f8fafc;
  color: #64748b;
  cursor: not-allowed;
}

.form-group small {
  font-size: 11px;
  color: #94a3b8;
}

.primary-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 11px 17px;
  background: #2563eb;
  color: white;
  border: none;
  border-radius: 7px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.primary-button:hover:not(:disabled) {
  background: #1d4ed8;
}

.primary-button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.alert {
  padding: 11px 14px;
  border-radius: 7px;
  font-size: 13px;
  margin-bottom: 18px;
}

.alert-error {
  color: #b91c1c;
  background: #fef2f2;
  border: 1px solid #fecaca;
}

.alert-success {
  color: #15803d;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
}

.password-hint {
  font-size: 12px;
  color: #64748b;
  margin: -5px 0 18px;
}

.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 650px) {
  .settings-card {
    padding: 18px;
  }

  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .page-heading h1 {
    font-size: 22px;
  }
}
</style>
