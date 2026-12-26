import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

function normalize(service) {
  const durationMinutes = Number(service.durationMinutes) || 60
  return {
    ...service,
    id: Number(service.id),
    price: Number(service.price) || 0,
    durationMinutes,
    duration: `${durationMinutes} 分钟`,
    category: service.category || '日常护理',
    color: service.color || '#1f715b',
    popular: Boolean(service.popular),
    active: service.active !== false
  }
}

export const useServicesStore = defineStore('services', () => {
  const services = ref([])
  const loading = ref(false)
  const loaded = ref(false)
  const error = ref('')
  const activeServices = computed(() => services.value.filter((service) => service.active))

  async function load(includeInactive = false) {
    loading.value = true
    error.value = ''
    try {
      const { data } = await api.get(includeInactive ? '/services/all' : '/services')
      services.value = (data.data || []).map(normalize)
      loaded.value = true
      return services.value
    } catch (requestError) {
      error.value = requestError.response?.data?.message || '服务项目加载失败'
      throw requestError
    } finally {
      loading.value = false
    }
  }

  async function saveService(service) {
    const durationVal = Number(service.durationMinutes) || Number.parseInt(service.duration, 10) || 60
    const payload = {
      name: service.name.trim(),
      description: service.description?.trim() || '',
      category: service.category?.trim() || '日常护理',
      color: service.color || '#1f715b',
      popular: Boolean(service.popular),
      durationMinutes: Math.min(480, Math.max(10, durationVal)),
      price: Number(service.price) || 0,
      active: service.active !== false
    }
    const response = service.id
      ? await api.put(`/services/${service.id}`, payload)
      : await api.post('/services', payload)
    const saved = normalize(response.data.data)
    const index = services.value.findIndex((item) => item.id === saved.id)
    if (index === -1) services.value.unshift(saved)
    else services.value.splice(index, 1, saved)
    return saved
  }

  async function toggleServiceActive(service) {
    return saveService({ ...service, active: !service.active })
  }

  async function removeService(id) {
    await api.delete(`/services/${id}`)
    services.value = services.value.filter((item) => item.id !== id)
  }

  function reset() {
    services.value = []
    loaded.value = false
  }

  return { services, activeServices, loading, loaded, error, load, saveService, toggleServiceActive, removeService, reset }
})
