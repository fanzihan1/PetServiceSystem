import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'
import { useAppointmentsStore } from './appointments'
import { usePetsStore } from './pets'

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem('pet-user') || 'null')
  } catch {
    localStorage.removeItem('pet-user')
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref(readStoredUser())
  const token = ref(localStorage.getItem('pet-token') || '')
  const isLoggedIn = computed(() => Boolean(token.value && user.value))
  const role = computed(() => user.value?.role || 'user')

  function persist(account) {
    user.value = account
    if (account.token) {
      token.value = account.token
      localStorage.setItem('pet-token', account.token)
    }
    localStorage.setItem('pet-user', JSON.stringify(account))
  }

  function normalizeAccount(data, fallbackToken = '') {
    return {
      id: data.userId ?? data.id,
      email: data.email,
      name: data.fullName,
      role: (data.role || 'USER').toString().toLowerCase(),
      phone: data.phone || '',
      address: data.address || '',
      token: data.token || fallbackToken || token.value
    }
  }

  async function login(payload) {
    const raw = (payload.username || '').trim()
    const identifier = raw === 'admin'
      ? 'admin@petservice.local'
      : raw === 'user'
        ? 'user@petservice.local'
        : raw

    const { data } = await api.post('/auth/login', { email: identifier, password: payload.password })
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

  async function fetchProfile() {
    if (!token.value) return null
    const { data } = await api.get('/users/me')
    const next = normalizeAccount(data.data, token.value)
    persist(next)
    return next
  }

  async function updateProfile(profile) {
    const { data } = await api.put('/users/me', {
      fullName: profile.name.trim(),
      email: profile.email.trim(),
      phone: profile.phone.trim(),
      address: profile.address?.trim() || ''
    })
    const next = normalizeAccount(data.data, data.data.token || token.value)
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
    try {
      useAppointmentsStore().reset()
      usePetsStore().reset()
    } catch {
      // Safe no-op if called outside active Pinia scope
    }
  }

  return { user, token, isLoggedIn, role, login, register, fetchProfile, updateProfile, updatePassword, logout }
})
