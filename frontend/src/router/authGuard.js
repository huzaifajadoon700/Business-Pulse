function getStoredUser() {
  try {
    const storedUser = localStorage.getItem('user')
    return storedUser ? JSON.parse(storedUser) : null
  } catch {
    return null
  }
}

export function requireAuth() {
  const token = localStorage.getItem('token')

  if (!token) {
    return '/login'
  }

  return true
}

export function guestOnly() {
  const token = localStorage.getItem('token')

  if (token) {
    return '/'
  }

  return true
}

export function requireAdmin() {
  const token = localStorage.getItem('token')
  const user = getStoredUser()

  if (!token) {
    return '/login'
  }

  if (user?.role?.toUpperCase() !== 'ADMIN') {
    return '/'
  }

  return true
}
