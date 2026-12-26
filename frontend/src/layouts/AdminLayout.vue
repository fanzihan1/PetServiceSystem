<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useAppointmentsStore } from '../stores/appointments'
import BrandMark from '../components/BrandMark.vue'
import UserMenu from '../components/UserMenu.vue'
import {
  Bell,
  Calendar,
  Close,
  DataAnalysis,
  House,
  Menu,
  OfficeBuilding,
  Service,
  SwitchButton,
  User
} from '@element-plus/icons-vue'

const auth = useAuthStore()
const appointmentsStore = useAppointmentsStore()
const route = useRoute()
const router = useRouter()
const mobileDrawerOpen = ref(false)

const nav = [
  { to: '/admin/dashboard', label: '经营概览', icon: DataAnalysis },
  { to: '/admin/appointments', label: '预约排班', icon: Calendar },
  { to: '/admin/services', label: '护理菜单', icon: Service },
  { to: '/admin/stores', label: '门店管理', icon: OfficeBuilding },
  { to: '/admin/customers', label: '客户与宠物', icon: User }
]

const currentTitle = computed(() => nav.find((item) => route.path.startsWith(item.to))?.label || '经营概览')
const pendingCount = computed(() => appointmentsStore.items.filter((i) => i.status === 'pending').length)
const syncTime = computed(() => {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
})

function logout() {
  auth.logout()
  router.push('/')
}

onMounted(() => {
  auth.fetchProfile().catch(() => {})
  appointmentsStore.loadAll().catch(() => {})
})
</script>

<template>
  <div class="workspace-shell admin-shell">
    <aside class="sidebar admin-sidebar desktop-sidebar">
      <RouterLink class="brand side-brand" to="/admin/dashboard">
        <BrandMark :size="32" inverted />
        <span class="brand-name">毛球管家</span>
      </RouterLink>

      <div class="side-label">门店管理后台</div>
      <nav class="side-nav" aria-label="后台导航">
        <RouterLink
          v-for="item in nav"
          :key="item.to"
          :to="item.to"
          :class="{ active: route.path.startsWith(item.to) }"
        >
          <component :is="item.icon" />
          <span>{{ item.label }}</span>
          <span v-if="item.to === '/admin/appointments' && pendingCount > 0" class="side-count-pill">
            {{ pendingCount }}
          </span>
        </RouterLink>
      </nav>

      <div class="admin-side-links">
        <RouterLink to="/" class="admin-storefront-link">
          <House /> 查看前台首页
        </RouterLink>
      </div>

      <div class="admin-side-status">
        <span class="status-dot"></span>
        <span>门店数据已同步</span>
        <small>更新于 {{ syncTime }}</small>
      </div>

      <button class="logout-button" type="button" @click="logout">
        <SwitchButton /> 退出后台
      </button>
    </aside>

    <transition name="menu-fade">
      <div v-if="mobileDrawerOpen" class="mobile-nav-overlay" @click.self="mobileDrawerOpen = false">
        <nav class="mobile-nav-panel">
          <div class="mobile-nav-head">
            <span class="brand"><BrandMark :size="28" /><span class="brand-name">毛球管家</span></span>
            <el-button text :icon="Close" aria-label="关闭菜单" @click="mobileDrawerOpen = false" />
          </div>
          <RouterLink v-for="item in nav" :key="item.to" :to="item.to" @click="mobileDrawerOpen = false">
            {{ item.label }}
          </RouterLink>
          <RouterLink to="/" @click="mobileDrawerOpen = false">返回前台首页</RouterLink>
          <div class="mobile-nav-footer">
            <el-button class="secondary-button full-button" @click="logout">退出后台</el-button>
          </div>
        </nav>
      </div>
    </transition>

    <section class="workspace-main">
      <header class="workspace-header">
        <div class="workspace-header-left">
          <el-button
            class="workspace-mobile-trigger"
            text
            :icon="Menu"
            aria-label="展开管理菜单"
            @click="mobileDrawerOpen = true"
          />
          <h1>{{ currentTitle }}</h1>
        </div>

        <div class="workspace-user">
          <el-popover placement="bottom-end" :width="280" trigger="click">
            <template #reference>
              <el-badge :value="pendingCount" :hidden="pendingCount === 0" class="notify-badge">
                <el-button text :icon="Bell" aria-label="待确认预约" />
              </el-badge>
            </template>
            <div class="notify-popover">
              <strong>待确认预约 ({{ pendingCount }})</strong>
              <template v-if="pendingCount > 0">
                <div
                  v-for="appt in appointmentsStore.items.filter((i) => i.status === 'pending').slice(0, 4)"
                  :key="appt.id"
                  class="notify-item"
                  @click="router.push('/admin/appointments')"
                >
                  <span>{{ appt.userName }} / {{ appt.pet }}（{{ appt.type }}）</span>
                  <small>{{ appt.date }} {{ appt.time }}，{{ appt.store }}</small>
                </div>
              </template>
              <p v-else>所有预约单均已处理。</p>
            </div>
          </el-popover>

          <UserMenu avatar-class="manager-avatar" subtitle="直营店长" />
        </div>
      </header>

      <main class="workspace-content">
        <RouterView />
      </main>
    </section>
  </div>
</template>
