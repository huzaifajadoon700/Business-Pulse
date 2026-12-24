import { describe, it, expect } from 'vitest'

import { mount, flushPromises } from '@vue/test-utils'
import App from '../App.vue'
import router from '../router'

describe('App', () => {
  it('sends signed-out visitors to the login page', async () => {
    localStorage.clear()
    router.push('/')
    await router.isReady()

    const wrapper = mount(App, { global: { plugins: [router] } })
    await flushPromises()

    expect(router.currentRoute.value.name).toBe('login')
    expect(wrapper.find('input[type="password"]').exists()).toBe(true)
  })

  it('keeps non-admins out of the employees page', async () => {
    localStorage.setItem('token', 'test-token')
    localStorage.setItem('user', JSON.stringify({ role: 'USER' }))

    await router.push('/employees')

    expect(router.currentRoute.value.name).toBe('dashboard')
    localStorage.clear()
  })
})
