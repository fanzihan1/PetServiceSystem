import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/',
    component: () => import('../layouts/PublicLayout.vue'),
    children: [
      { path: '', name: 'home', meta: { title: '首页' }, component: () => import('../views/public/HomeView.vue') },
      { path: 'services', name: 'services', meta: { title: '护理项目' }, component: () => import('../views/public/ServicesView.vue') },
      { path: 'stores', name: 'stores', meta: { title: '直营门店' }, component: () => import('../views/public/StoresView.vue') }
    ]
  },
  { path: '/login', name: 'login', meta: { title: '登录' }, component: () => import('../views/public/LoginView.vue') },
  { path: '/register', name: 'register', meta: { title: '免费注册' }, component: () => import('../views/public/RegisterView.vue') },
  {
    path: '/app',
    component: () => import('../layouts/AppLayout.vue'),
    meta: { requiresAuth: true, role: 'user' },
    children: [
      { path: '', redirect: '/app/overview' },
      { path: 'overview', name: 'user-overview', meta: { title: '我的空间' }, component: () => import('../views/user/OverviewView.vue') },
      { path: 'appointments', name: 'appointments', meta: { title: '我的预约' }, component: () => import('../views/user/AppointmentsView.vue') },
      { path: 'pets', name: 'pets', meta: { title: '我的毛孩子' }, component: () => import('../views/user/PetsView.vue') },
      { path: 'profile', name: 'profile', meta: { title: '个人资料' }, component: () => import('../views/user/ProfileView.vue') }
    ]
  },
  {
    path: '/admin',
    component: () => import('../layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, role: 'admin' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'admin-dashboard', meta: { title: '经营概览 · 管理后台' }, component: () => import('../views/admin/DashboardView.vue') },
      { path: 'appointments', name: 'admin-appointments', meta: { title: '预约管理 · 管理后台' }, component: () => import('../views/admin/AdminAppointmentsView.vue') },
      { path: 'services', name: 'admin-services', meta: { title: '服务项目 · 管理后台' }, component: () => import('../views/admin/AdminServicesView.vue') },
      { path: 'stores', name: 'admin-stores', meta: { title: '门店管理 · 管理后台' }, component: () => import('../views/admin/AdminStoresView.vue') },
      { path: 'customers', name: 'admin-customers', meta: { title: '客户与宠物 · 管理后台' }, component: () => import('../views/admin/AdminCustomersView.vue') }
    ]
  },
  {
    path: '/assistant',
    component: () => import('../layouts/PublicLayout.vue'),
    meta: { requiresAuth: true, title: 'AI 宠物管家' },
    children: [
      { path: '', name: 'assistant', meta: { title: 'AI 宠物管家' }, component: () => import('../views/public/PetAssistantView.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) {
      return new Promise((resolve) => {
        setTimeout(() => {
          resolve({ el: to.hash, behavior: 'smooth', top: 84 })
        }, 80)
      })
    }
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.role && auth.role !== to.meta.role) {
    return auth.role === 'admin' ? { name: 'admin-dashboard' } : { name: 'user-overview' }
  }
  if (['login', 'register'].includes(to.name) && auth.isLoggedIn) {
    return auth.role === 'admin' ? { name: 'admin-dashboard' } : { name: 'user-overview' }
  }
})

router.afterEach((to) => {
  const pageTitle = to.meta?.title
  document.title = pageTitle ? `${pageTitle} · 毛球管家` : '毛球管家 · 自然奢护宠物美容预约系统'
})

export default router
