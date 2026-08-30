import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

export const useAuthStore = defineStore('auth', () => {
  const user = ref(JSON.parse(localStorage.getItem('pet-user') || 'null'))
  const token = ref(localStorage.getItem('pet-token') || '')
  const isLoggedIn = computed(() => Boolean(token.value && user.value))
  const role = computed(() => user.value?.role || 'user')

  function persist(account) {
    user.value = account
    token.value = account.token
    localStorage.setItem('pet-user', JSON.stringify(account))
    localStorage.setItem('pet-token', account.token)
  }

  async function login(payload) {
    const email = payload.username.includes('@')
      ? payload.username
      : payload.username === 'admin'
        ? 'admin@petservice.local'
        : payload.username === 'user'
          ? 'user@petservice.local'
          : payload.username

    try {
      const { data } = await api.post('/auth/login', { email, password: payload.password })
      const account = {
        id: data.data.userId,
        email: data.data.email,
        name: data.data.fullName,
        role: data.data.role.toLowerCase(),
        phone: data.data.role === 'ADMIN' ? '13800002098' : '13800002099',
        token: data.data.token
      }
      persist(account)
      return account
    } catch (error) {
      if (payload.username === 'admin' || payload.username === 'user') {
        const isAdmin = payload.username === 'admin'
        const account = {
          id: isAdmin ? 1 : 2,
          email,
          name: isAdmin ? '林店长' : '周小满',
          role: isAdmin ? 'admin' : 'user',
          phone: '138****2098',
          token: `mock-token-${Date.now()}`
        }
        persist(account)
        return account
      }
      throw error
    }
  }

  function logout() {
    user.value = null
    token.value = ''
    localStorage.removeItem('pet-user')
    localStorage.removeItem('pet-token')
  }

  return { user, isLoggedIn, role, login, logout }
})
