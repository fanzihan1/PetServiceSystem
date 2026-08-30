<script setup>
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { Calendar, House, Star, User, SwitchButton, Plus, Bell } from '@element-plus/icons-vue'
import { computed } from 'vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const nav = [
  { to: '/app/overview', label: '概览', icon: House },
  { to: '/app/appointments', label: '我的预约', icon: Calendar },
  { to: '/app/pets', label: '我的毛孩子', icon: Star },
  { to: '/app/profile', label: '个人资料', icon: User }
]
const currentTitle = computed(() => nav.find((item) => route.path.startsWith(item.to))?.label || '概览')
function logout() { auth.logout(); router.push('/') }
</script>

<template>
  <div class="workspace-shell">
    <aside class="sidebar">
      <RouterLink class="brand side-brand" to="/"><span class="brand-mark"><Star /></span><span>毛球管家</span></RouterLink>
      <div class="side-label">我的空间</div>
      <nav class="side-nav"><RouterLink v-for="item in nav" :key="item.to" :to="item.to" :class="{ active: route.path.startsWith(item.to) }"><component :is="item.icon" />{{ item.label }}</RouterLink></nav>
      <div class="side-note"><div class="note-icon">✦</div><strong>本周护理提醒</strong><p>豆豆的下次美容时间快到了，提前预约更从容。</p><RouterLink to="/app/appointments">去看看 <Plus /></RouterLink></div>
      <button class="logout-button" @click="logout"><SwitchButton />退出登录</button>
    </aside>
    <section class="workspace-main">
      <header class="workspace-header"><div><div class="eyebrow">PERSONAL SPACE</div><h1>{{ currentTitle }}</h1></div><div class="workspace-user"><el-button text :icon="Bell" aria-label="通知" /><span class="avatar">周</span><div><strong>{{ auth.user?.name }}</strong><small>宠物家长</small></div></div></header>
      <main class="workspace-content"><RouterView /></main>
    </section>
  </div>
</template>
