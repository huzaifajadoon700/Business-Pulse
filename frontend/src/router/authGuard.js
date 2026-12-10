export function requireAuth(to, from, next) {
  const token = localStorage.getItem('token')

  if (token) {
    next()
  } else {
    next('/login')
  }
}

export function guestOnly(to, from, next) {
  const token = localStorage.getItem('token')

  if (token) {
    next('/')
  } else {
    next()
  }
}
export function requireAdmin(to, from, next) {
  const token = localStorage.getItem('token')

  let user = null

  try {
    user = JSON.parse(localStorage.getItem('user'))
  } catch {
    user = null
  }

  if (!token) {
    next('/login')
  } else if (user?.role?.toUpperCase() === 'ADMIN') {
    next()
  } else {
    next('/')
  }
}
