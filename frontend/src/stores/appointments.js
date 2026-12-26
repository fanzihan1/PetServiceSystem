import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

const statusMap = {
  BOOKED: 'pending',
  CONFIRMED: 'confirmed',
  COMPLETED: 'completed',
  CANCELLED: 'cancelled',
  NO_SHOW: 'noshow'
}

export const APPOINTMENT_STATUS_META = {
  pending: { label: '待确认', pillClass: 'pending' },
  confirmed: { label: '已确认', pillClass: 'confirmed' },
  completed: { label: '已完成', pillClass: 'completed' },
  cancelled: { label: '已取消', pillClass: 'cancelled' },
  noshow: { label: '未到店', pillClass: 'noshow' }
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
  const mappedStatus = statusMap[item.status] || item.status?.toLowerCase() || 'pending'
  return {
    ...item,
    id: Number(item.id),
    userName: item.userName || '',
    userPhone: item.userPhone || '',
    pet: item.petName || item.pet || '',
    petSpecies: item.petSpecies || '',
    petBreed: item.petBreed || '',
    type: item.serviceName || item.type || '',
    durationMinutes: Number(item.durationMinutes) || 60,
    store: item.storeName || item.store || '',
    price: Number(item.price) || 0,
    notes: item.notes || '',
    cancellationReason: item.cancellationReason || '',
    groomerNote: item.groomerNote || '',
    rating: item.rating ? Number(item.rating) : null,
    reviewComment: item.reviewComment || '',
    reviewedAt: item.reviewedAt || null,
    date: display.date,
    time: display.time,
    status: APPOINTMENT_STATUS_META[mappedStatus] ? mappedStatus : 'pending'
  }
}

export const useAppointmentsStore = defineStore('appointments', () => {
  const items = ref([])
  const reviews = ref([])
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

  async function fetchAvailability({ storeName, serviceId, date, excludeAppointmentId }) {
    const params = { storeName, date }
    if (serviceId) params.serviceId = Number(serviceId)
    if (excludeAppointmentId) params.excludeAppointmentId = Number(excludeAppointmentId)
    const { data } = await api.get('/appointments/availability', { params })
    return data.data
  }

  async function fetchPublicReviews() {
    const { data } = await api.get('/appointments/reviews')
    reviews.value = data.data || []
    return reviews.value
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

  async function rescheduleAppointment(id, payload) {
    const scheduledAt = new Date(`${payload.date}T${payload.time}:00`).toISOString()
    const { data } = await api.put(`/appointments/${id}/reschedule`, {
      storeName: payload.storeName,
      scheduledAt,
      notes: payload.notes ?? ''
    })
    const updated = normalize(data.data)
    replace(updated)
    return updated
  }

  async function cancelAppointment(id, reason) {
    const { data } = await api.post(`/appointments/${id}/cancel`, { reason })
    const updated = normalize(data.data)
    replace(updated)
    return updated
  }

  async function reviewAppointment(id, payload) {
    const { data } = await api.post(`/appointments/${id}/review`, {
      rating: Number(payload.rating),
      comment: payload.comment.trim()
    })
    const updated = normalize(data.data)
    replace(updated)
    return updated
  }

  async function updateStatus(id, status, extra = {}) {
    const backendStatus = Object.entries(statusMap).find(([, value]) => value === status)?.[0] || status.toUpperCase()
    const body = { status: backendStatus }
    if (extra.groomerNote !== undefined) body.groomerNote = extra.groomerNote
    if (extra.cancellationReason !== undefined) body.cancellationReason = extra.cancellationReason
    const { data } = await api.patch(`/appointments/${id}/status`, body)
    const updated = normalize(data.data)
    replace(updated)
    return updated
  }

  function replace(updated) {
    const index = items.value.findIndex((item) => item.id === updated.id)
    if (index !== -1) items.value.splice(index, 1, updated)
  }

  function reset() {
    items.value = []
    error.value = ''
  }

  return {
    items,
    reviews,
    upcoming,
    loading,
    error,
    loadMine,
    loadAll,
    fetchAvailability,
    fetchPublicReviews,
    createAppointment,
    rescheduleAppointment,
    cancelAppointment,
    reviewAppointment,
    updateStatus,
    reset
  }
})
