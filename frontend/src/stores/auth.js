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

  function normalizeAccount(data) {
    return {
      id: data.userId,
      email: data.email,
      name: data.fullName,
      role: data.role.toLowerCase(),
      phone: data.phone || '',
      address: data.address || '',
      token: data.token
    }
  }

  async function login(payload) {
    const email = payload.username.includes('@')
      ? payload.username
      : payload.username === 'admin'
        ? 'admin@petservice.local'
        : payload.username === 'user'
          ? 'user@petservice.local'
          : payload.username

    const { data } = await api.post('/auth/login', { email, password: payload.password })
    const account = normalizeAccount(data.data)
    persist(account)
    return account
  }

  async function register(payload) {
    const { data } = await api.post('/auth/register', {
      fullName: payload.fullName.trim(),
      phone: payload.phone.trim(),
      email: payload.email.trim(),
      password: payload.password
    })
    const account = normalizeAccount(data.data)
    persist(account)
    return account
  }

  async function updateProfile(profile) {
    const { data } = await api.put('/users/me', {
      fullName: profile.name,
      email: profile.email,
      phone: profile.phone,
      address: profile.address
    })
    const next = {
      ...user.value,
      id: data.data.id,
      email: data.data.email,
      name: data.data.fullName,
      phone: data.data.phone || '',
      address: data.data.address || ''
    }
    persist(next)
    return next
  }

  async function updatePassword(payload) {
    await api.put('/users/me/password', {
      currentPassword: payload.currentPassword,
      newPassword: payload.newPassword
    })
  }

  function logout() {
    user.value = null
    token.value = ''
    localStorage.removeItem('pet-user')
    localStorage.removeItem('pet-token')
  }

  return { user, isLoggedIn, role, login, register, updateProfile, updatePassword, logout }
})
