import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

function normalize(store) {
  return {
    ...store,
    id: Number(store.id),
    rating: Number(store.rating) || 4.9,
    businessHours: store.businessHours || '09:00-19:00',
    capacity: Number(store.capacity) || 3,
    active: store.active !== false,
    managerName: store.managerName || '值班店长',
    description: store.description || '独立消毒洗护台、恒温柔风烘干与透明可视空间。',
    todayBookings: Number(store.todayBookings) || 0,
    reviewCount: Number(store.reviewCount) || 0,
    slots: store.slots || '今日可约'
  }
}

export const useStoresStore = defineStore('stores', () => {
  const items = ref([])
  const loading = ref(false)
  const error = ref('')
  const activeStores = computed(() => items.value.filter((store) => store.active))

  async function load(includeInactive = false) {
    loading.value = true
    error.value = ''
    try {
      const { data } = await api.get(includeInactive ? '/stores/all' : '/stores')
      items.value = (data.data || []).map(normalize)
      return items.value
    } catch (requestError) {
      error.value = requestError.response?.data?.message || '门店加载失败'
      throw requestError
    } finally {
      loading.value = false
    }
  }

  async function saveStore(store) {
    const payload = {
      name: store.name.trim(),
      address: store.address.trim(),
      phone: store.phone?.trim() || '',
      distance: store.distance?.trim() || '同城直达',
      rating: Number(store.rating) || 4.9,
      businessHours: store.businessHours?.trim() || '09:00-19:00',
      capacity: Number(store.capacity) || 3,
      active: store.active !== false,
      managerName: store.managerName?.trim() || '',
      description: store.description?.trim() || ''
    }
    const { data } = store.id
      ? await api.put(`/stores/${store.id}`, payload)
      : await api.post('/stores', payload)
    const saved = normalize(data.data)
    const index = items.value.findIndex((item) => item.id === saved.id)
    if (index === -1) items.value.unshift(saved)
    else items.value.splice(index, 1, saved)
    return saved
  }

  async function toggleStoreActive(store) {
    return saveStore({ ...store, active: !store.active })
  }

  async function removeStore(id) {
    await api.delete(`/stores/${id}`)
    items.value = items.value.filter((item) => item.id !== id)
  }

  return { items, activeStores, loading, error, load, saveStore, toggleStoreActive, removeStore }
})
