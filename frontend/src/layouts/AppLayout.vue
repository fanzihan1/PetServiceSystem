<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { usePetsStore } from '../stores/pets'
import { useAppointmentsStore } from '../stores/appointments'
import BrandMark from '../components/BrandMark.vue'
import UserMenu from '../components/UserMenu.vue'
import { Bell, Calendar, ChatDotRound, Close, House, Menu, Star, User } from '@element-plus/icons-vue'

const auth = useAuthStore()
const petsStore = usePetsStore()
const appointmentsStore = useAppointmentsStore()
const route = useRoute()
const router = useRouter()

const reminderDismissed = ref(false)
const mobileDrawerOpen = ref(false)

const nav = [
  { to: '/app/overview', label: '空间概览', icon: House },
  { to: '/app/appointments', label: '我的预约', icon: Calendar },
  { to: '/app/pets', label: '毛孩子档案', icon: Star },
  { to: '/app/profile', label: '个人资料', icon: User }
]

const currentTitle = computed(() => nav.find((item) => route.path.startsWith(item.to))?.label || '空间概览')
const primaryPetName = computed(() => petsStore.items[0]?.name || '毛孩子')
const upcomingCount = computed(() => appointmentsStore.upcoming.length)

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
  if (userId) localStorage.setItem(`pet-care-reminder-dismissed-${userId}`, 'true')
  reminderDismissed.value = true
}

onMounted(() => {
  auth.fetchProfile().catch(() => {})
  if (!petsStore.items.length) petsStore.load().catch(() => {})
  if (!appointmentsStore.items.length) appointmentsStore.loadMine().catch(() => {})
})
</script>

<template>
  <div class="workspace-shell">
    <aside class="sidebar desktop-sidebar">
      <RouterLink class="brand side-brand" to="/">
        <BrandMark :size="32" />
        <span class="brand-name">毛球管家</span>
      </RouterLink>

      <div class="side-label">家长中心</div>
      <nav class="side-nav" aria-label="家长中心导航">
        <RouterLink
          v-for="item in nav"
          :key="item.to"
          :to="item.to"
          :class="{ active: route.path.startsWith(item.to) }"
        >
          <component :is="item.icon" />
          <span>{{ item.label }}</span>
        </RouterLink>
        <RouterLink to="/assistant" class="side-nav-special">
          <ChatDotRound />
          <span>AI 护理管家</span>
        </RouterLink>
      </nav>

      <div v-if="showReminder" class="side-note">
        <strong>洗护周期提醒</strong>
        <p>{{ primaryPetName }} 建议每 2 至 3 周洗护一次，提前选时段更从容。</p>
        <RouterLink :to="{ path: '/app/appointments', query: { book: '1' } }" @click="dismissReminder">
          预约洗护
        </RouterLink>
      </div>
    </aside>

    <transition name="menu-fade">
      <div v-if="mobileDrawerOpen" class="mobile-nav-overlay" @click.self="mobileDrawerOpen = false">
        <nav class="mobile-nav-panel">
          <div class="mobile-nav-head">
            <RouterLink class="brand" to="/" @click="mobileDrawerOpen = false">
              <BrandMark :size="28" /><span class="brand-name">毛球管家</span>
            </RouterLink>
            <el-button text :icon="Close" aria-label="关闭菜单" @click="mobileDrawerOpen = false" />
          </div>
          <RouterLink v-for="item in nav" :key="item.to" :to="item.to" @click="mobileDrawerOpen = false">
            {{ item.label }}
          </RouterLink>
          <RouterLink to="/assistant" @click="mobileDrawerOpen = false">AI 护理管家</RouterLink>
          <RouterLink to="/services" @click="mobileDrawerOpen = false">浏览护理菜单</RouterLink>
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
            aria-label="展开菜单"
            @click="mobileDrawerOpen = true"
          />
          <h1>{{ currentTitle }}</h1>
        </div>

        <div class="workspace-user">
          <el-popover placement="bottom-end" :width="280" trigger="click">
            <template #reference>
              <el-badge :value="upcomingCount" :hidden="upcomingCount === 0" class="notify-badge">
                <el-button text :icon="Bell" aria-label="到店提醒" />
              </el-badge>
            </template>
            <div class="notify-popover">
              <strong>近期到店提醒</strong>
              <template v-if="upcomingCount > 0">
                <div
                  v-for="appt in appointmentsStore.upcoming.slice(0, 3)"
                  :key="appt.id"
                  class="notify-item"
                  @click="router.push('/app/appointments')"
                >
                  <span>{{ appt.pet }}（{{ appt.type }}）</span>
                  <small>{{ appt.date }} {{ appt.time }}，{{ appt.store }}</small>
                </div>
              </template>
              <p v-else>暂无待到店预约，随时可以为毛孩子安排洗护。</p>
            </div>
          </el-popover>

          <UserMenu profile-path="/app/profile" subtitle="宠物家长" />
        </div>
      </header>

      <main class="workspace-content">
        <RouterView />
      </main>
    </section>
  </div>
</template>
