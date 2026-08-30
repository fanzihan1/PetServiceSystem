import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { appointments as seed } from '../data/mock'

export const useAppointmentsStore = defineStore('appointments', () => {
  const items = ref([...seed])
  const upcoming = computed(() => items.value.filter((item) => ['confirmed', 'pending'].includes(item.status)))

  function addAppointment(appointment) {
    items.value.unshift({ id: `PA-${Date.now()}`, status: 'pending', ...appointment })
  }

  function cancelAppointment(id) {
    const item = items.value.find((appointment) => appointment.id === id)
    if (item) item.status = 'cancelled'
  }

  function updateStatus(id, status) {
    const item = items.value.find((appointment) => appointment.id === id)
    if (item) item.status = status
  }

  return { items, upcoming, addAppointment, cancelAppointment, updateStatus }
})
