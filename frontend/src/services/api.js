import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
  headers: { 'Content-Type': 'application/json' }
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('pet-token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && localStorage.getItem('pet-token')) {
      localStorage.removeItem('pet-token')
      localStorage.removeItem('pet-user')
      const redirect = `${window.location.pathname}${window.location.search}`
      window.location.assign(`/login?expired=1&redirect=${encodeURIComponent(redirect)}`)
    }
    return Promise.reject(error)
  }
)

export default api
