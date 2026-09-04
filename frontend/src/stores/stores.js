import { ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

export const useStoresStore = defineStore('stores', () => {
  const items = ref([])
  const loading = ref(false)
  const error = ref('')

  async function load() {
    loading.value = true
    error.value = ''
    try {
      const { data } = await api.get('/stores')
      items.value = data.data || []
      return items.value
    } catch (requestError) {
      error.value = requestError.response?.data?.message || '门店加载失败'
      throw requestError
    } finally {
      loading.value = false
    }
  }

  return { items, loading, error, load }
})
