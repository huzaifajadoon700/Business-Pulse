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
