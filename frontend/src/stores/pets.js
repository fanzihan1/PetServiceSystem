import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import api from '../services/api'

export function speciesAvatar(species = '') {
  const s = species.toLowerCase()
  if (s.includes('猫') || s.includes('cat')) return '🐱'
  if (s.includes('兔') || s.includes('rabbit')) return '🐰'
  if (s.includes('仓鼠') || s.includes('豚鼠') || s.includes('龙猫') || s.includes('小宠')) return '🐹'
  if (s.includes('狗') || s.includes('犬') || s.includes('dog')) return '🐶'
  return '🐾'
}

export function formatPetAge(ageYears, ageMonths) {
  const y = ageYears == null ? null : Number(ageYears)
  const m = ageMonths == null ? null : Number(ageMonths)
  if ((y == null || y === 0) && (m == null || m === 0)) {
    return y === 0 ? '幼宠 (<1岁)' : '未填写'
  }
  const parts = []
  if (y && y > 0) parts.push(`${y} 岁`)
  if (m && m > 0) parts.push(`${m} 个月`)
  return parts.join(' ') || '未填写'
}

function normalize(pet) {
  const species = pet.species || pet.type || '狗狗'
  const ageYears = pet.ageYears == null ? null : Number(pet.ageYears)
  const ageMonths = pet.ageMonths == null ? null : Number(pet.ageMonths)
  return {
    ...pet,
    id: Number(pet.id),
    type: species,
    species,
    breed: pet.breed || '',
    ageYears,
    ageMonths,
    age: formatPetAge(ageYears, ageMonths),
    weight: pet.weight || '',
    gender: pet.gender || '',
    sterilized: Boolean(pet.sterilized),
    note: pet.notes || '',
    notes: pet.notes || '',
    avatar: speciesAvatar(species)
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
    const ageYears = pet.ageYears === '' || pet.ageYears == null ? null : Number(pet.ageYears)
    const ageMonths = pet.ageMonths === '' || pet.ageMonths == null ? null : Number(pet.ageMonths)
    const payload = {
      name: pet.name.trim(),
      species: pet.species || pet.type || '狗狗',
      breed: pet.breed?.trim() || '',
      ageYears: Number.isNaN(ageYears) ? null : ageYears,
      ageMonths: Number.isNaN(ageMonths) ? null : ageMonths,
      weight: pet.weight?.toString().trim() || '',
      gender: pet.gender || '',
      sterilized: Boolean(pet.sterilized),
      notes: (pet.note ?? pet.notes ?? '').trim()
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

  function reset() {
    items.value = []
    error.value = ''
  }

  return { items, count, loading, error, load, savePet, removePet, reset }
})
