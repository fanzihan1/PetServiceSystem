<script setup>
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ArrowDown, Calendar, House, Star, User, SwitchButton, Plus, Bell } from '@element-plus/icons-vue'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const reminderDismissed = ref(false)
const userMenuOpen = ref(false)
const userMenuRef = ref(null)
const nav = [
  { to: '/app/overview', label: '概览', icon: House },
  { to: '/app/appointments', label: '我的预约', icon: Calendar },
  { to: '/app/pets', label: '我的毛孩子', icon: Star },
  { to: '/app/profile', label: '个人资料', icon: User }
]
const currentTitle = computed(() => nav.find((item) => route.path.startsWith(item.to))?.label || '概览')
const showReminder = computed(() => (
  Boolean(auth.user?.id) &&
  !reminderDismissed.value &&
  !route.path.startsWith('/app/appointments')
))

watch(() => auth.user?.id, (userId) => {
  reminderDismissed.value = userId
    ? localStorage.getItem(`pet-care-reminder-dismissed-${userId}`) === 'true'
    : false
}, { immediate: true })

function dismissReminder() {
  const userId = auth.user?.id
  if (userId) {
    localStorage.setItem(`pet-care-reminder-dismissed-${userId}`, 'true')
  }
  reminderDismissed.value = true
}

function toggleUserMenu() {
  userMenuOpen.value = !userMenuOpen.value
}

function closeUserMenu() {
  userMenuOpen.value = false
}

function goToProfile() {
  closeUserMenu()
  router.push('/app/profile')
}

function logout() {
  closeUserMenu()
  auth.logout()
  router.push('/')
}

function handleDocumentPointerDown(event) {
  if (userMenuRef.value && !userMenuRef.value.contains(event.target)) {
    closeUserMenu()
  }
}

onMounted(() => document.addEventListener('pointerdown', handleDocumentPointerDown))
onBeforeUnmount(() => document.removeEventListener('pointerdown', handleDocumentPointerDown))
</script>

<template>
  <div class="workspace-shell">
    <aside class="sidebar">
      <RouterLink class="brand side-brand" to="/">
        <span class="brand-mark"><Star /></span>
        <span>毛球管家</span>
      </RouterLink>
      <div class="side-label">我的空间</div>
      <nav class="side-nav">
        <RouterLink
          v-for="item in nav"
          :key="item.to"
          :to="item.to"
          :class="{ active: route.path.startsWith(item.to) }"
        >
          <component :is="item.icon" />
          {{ item.label }}
        </RouterLink>
      </nav>
      <div v-if="showReminder" class="side-note">
        <div class="note-icon">✦</div>
        <strong>本周护理提醒</strong>
        <p>豆豆的下次美容时间快到了，提前预约更从容。</p>
        <RouterLink to="/app/appointments" @click="dismissReminder">
          去看看 <Plus />
        </RouterLink>
      </div>
    </aside>
    <section class="workspace-main">
      <header class="workspace-header">
        <div>
          <div class="eyebrow">PERSONAL SPACE</div>
          <h1>{{ currentTitle }}</h1>
        </div>
        <div class="workspace-user">
          <el-button text :icon="Bell" aria-label="通知" @click="ElMessage.info('暂无新通知')" />
          <div ref="userMenuRef" class="user-menu">
            <button
              class="workspace-user-trigger"
              type="button"
              aria-label="打开用户菜单"
              aria-haspopup="menu"
              :aria-expanded="userMenuOpen"
              @click="toggleUserMenu"
            >
              <span class="avatar">{{ auth.user?.name?.slice(0, 1) || '周' }}</span>
              <span class="workspace-user-info">
                <strong>{{ auth.user?.name }}</strong>
                <small>宠物家长</small>
              </span>
              <ArrowDown class="workspace-user-caret" />
            </button>
            <div v-if="userMenuOpen" class="user-menu-panel">
              <button type="button" @click="goToProfile">
                <User />个人资料
              </button>
              <button type="button" class="user-menu-logout" @click="logout">
                <SwitchButton />退出登录
              </button>
            </div>
          </div>
        </div>
      </header>
      <main class="workspace-content">
        <RouterView />
      </main>
    </section>
  </div>
</template>
