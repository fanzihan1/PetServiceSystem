import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/',
    component: () => import('../layouts/PublicLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('../views/public/HomeView.vue') },
      { path: 'services', name: 'services', component: () => import('../views/public/ServicesView.vue') },
      { path: 'stores', name: 'stores', component: () => import('../views/public/StoresView.vue') }
    ]
  },
  { path: '/login', name: 'login', component: () => import('../views/public/LoginView.vue') },
  { path: '/register', name: 'register', component: () => import('../views/public/RegisterView.vue') },
  {
    path: '/app',
    component: () => import('../layouts/AppLayout.vue'),
    meta: { requiresAuth: true, role: 'user' },
    children: [
      { path: '', redirect: '/app/overview' },
      { path: 'overview', name: 'user-overview', component: () => import('../views/user/OverviewView.vue') },
      { path: 'appointments', name: 'appointments', component: () => import('../views/user/AppointmentsView.vue') },
      { path: 'pets', name: 'pets', component: () => import('../views/user/PetsView.vue') },
      { path: 'profile', name: 'profile', component: () => import('../views/user/ProfileView.vue') }
    ]
  },
  {
    path: '/admin',
    component: () => import('../layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, role: 'admin' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'admin-dashboard', component: () => import('../views/admin/DashboardView.vue') },
      { path: 'appointments', name: 'admin-appointments', component: () => import('../views/admin/AdminAppointmentsView.vue') },
      { path: 'services', name: 'admin-services', component: () => import('../views/admin/AdminServicesView.vue') },
      { path: 'customers', name: 'admin-customers', component: () => import('../views/admin/AdminCustomersView.vue') }
    ]
  },
  {
    path: '/assistant',
    component: () => import('../layouts/PublicLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      { path: '', name: 'assistant', component: () => import('../views/public/PetAssistantView.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.isLoggedIn) return { name: 'login', query: { redirect: to.fullPath } }
  if (to.meta.role && auth.role !== to.meta.role) return auth.role === 'admin' ? { name: 'admin-dashboard' } : { name: 'user-overview' }
  if (['login', 'register'].includes(to.name) && auth.isLoggedIn) return auth.role === 'admin' ? { name: 'admin-dashboard' } : { name: 'user-overview' }
})

export default router
