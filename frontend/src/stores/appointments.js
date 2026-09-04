import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

const statusMap = {
  BOOKED: 'pending',
  CONFIRMED: 'confirmed',
  COMPLETED: 'completed',
  CANCELLED: 'cancelled'
}

function formatDateTime(scheduledAt) {
  const date = new Date(scheduledAt)
  const pad = (value) => String(value).padStart(2, '0')
  return {
    date: `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`,
    time: `${pad(date.getHours())}:${pad(date.getMinutes())}`
  }
}

function normalize(item) {
  const display = formatDateTime(item.scheduledAt)
  return {
    ...item,
    id: Number(item.id),
    userName: item.userName || '',
    pet: item.petName || item.pet || '',
    type: item.serviceName || item.type || '',
    store: item.storeName || item.store || '',
    price: Number(item.price) || 0,
    cancellationReason: item.cancellationReason || '',
    date: display.date,
    time: display.time,
    status: statusMap[item.status] || item.status?.toLowerCase() || 'pending'
  }
}

export const useAppointmentsStore = defineStore('appointments', () => {
  const items = ref([])
  const loading = ref(false)
  const error = ref('')
  const upcoming = computed(() => items.value
    .filter((item) => ['confirmed', 'pending'].includes(item.status) && new Date(item.scheduledAt) >= new Date())
    .sort((a, b) => new Date(a.scheduledAt) - new Date(b.scheduledAt)))

  async function loadMine() {
    return load('/appointments')
  }

  async function loadAll() {
    return load('/admin/appointments')
  }

  async function load(url) {
    loading.value = true
    error.value = ''
    try {
      const { data } = await api.get(url)
      items.value = (data.data || []).map(normalize)
      return items.value
    } catch (requestError) {
      error.value = requestError.response?.data?.message || '预约记录加载失败'
      throw requestError
    } finally {
      loading.value = false
    }
  }

  async function createAppointment(payload) {
    const scheduledAt = new Date(`${payload.date}T${payload.time}:00`).toISOString()
    const { data } = await api.post('/appointments', {
      petId: Number(payload.petId),
      serviceId: Number(payload.serviceId),
      storeName: payload.storeName,
      scheduledAt,
      notes: payload.notes || ''
    })
    const created = normalize(data.data)
    items.value.unshift(created)
    return created
  }

  async function cancelAppointment(id, reason) {
    const { data } = await api.post(`/appointments/${id}/cancel`, { reason })
    const updated = normalize(data.data)
    replace(updated)
    return updated
  }

  async function updateStatus(id, status) {
    const backendStatus = Object.entries(statusMap).find(([, value]) => value === status)?.[0] || status.toUpperCase()
    const { data } = await api.patch(`/appointments/${id}/status`, { status: backendStatus })
    const updated = normalize(data.data)
    replace(updated)
    return updated
  }

  function replace(updated) {
    const index = items.value.findIndex((item) => item.id === updated.id)
    if (index !== -1) items.value.splice(index, 1, updated)
  }

  return { items, upcoming, loading, error, loadMine, loadAll, createAppointment, cancelAppointment, updateStatus }
})
