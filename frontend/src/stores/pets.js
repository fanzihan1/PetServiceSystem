import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

function normalize(pet) {
  const species = pet.species || pet.type || '狗狗'
  return {
    ...pet,
    id: Number(pet.id),
    type: species,
    species,
    age: pet.ageYears == null ? '' : `${pet.ageYears} 岁`,
    weight: pet.weight || '',
    note: pet.notes || '',
    avatar: species.includes('猫') || species.toLowerCase() === 'cat' ? '🐱' : '🐶'
  }
}

export const usePetsStore = defineStore('pets', () => {
  const items = ref([])
  const loading = ref(false)
  const error = ref('')
  const count = computed(() => items.value.length)

  async function load() {
    loading.value = true
    error.value = ''
    try {
      const { data } = await api.get('/pets')
      items.value = (data.data || []).map(normalize)
      return items.value
    } catch (requestError) {
      error.value = requestError.response?.data?.message || '宠物档案加载失败'
      throw requestError
    } finally {
      loading.value = false
    }
  }

  async function savePet(pet) {
    const ageYears = Number.parseInt(pet.age, 10)
    const payload = {
      name: pet.name.trim(),
      species: pet.species || pet.type || '狗狗',
      breed: pet.breed || '',
      ageYears: Number.isNaN(ageYears) ? null : ageYears,
      weight: pet.weight || '',
      notes: pet.note || pet.notes || ''
    }
    const { data } = pet.id
      ? await api.put(`/pets/${pet.id}`, payload)
      : await api.post('/pets', payload)
    const saved = normalize(data.data)
    const index = items.value.findIndex((item) => item.id === saved.id)
    if (index === -1) items.value.push(saved)
    else items.value.splice(index, 1, saved)
    return saved
  }

  async function removePet(id) {
    await api.delete(`/pets/${id}`)
    items.value = items.value.filter((pet) => pet.id !== id)
  }

  return { items, count, loading, error, load, savePet, removePet }
})
