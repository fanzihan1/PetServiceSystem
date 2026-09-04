<script setup>
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { Calendar, DataAnalysis, Service, User, SwitchButton, Star, Bell } from '@element-plus/icons-vue'
import { computed } from 'vue'
import { ElMessage } from 'element-plus'

const auth = useAuthStore(); const route = useRoute(); const router = useRouter()
const nav = [
  { to: '/admin/dashboard', label: '经营概览', icon: DataAnalysis },
  { to: '/admin/appointments', label: '预约管理', icon: Calendar },
  { to: '/admin/services', label: '服务项目', icon: Service },
  { to: '/admin/customers', label: '客户与宠物', icon: User }
]
const currentTitle = computed(() => nav.find((item) => route.path.startsWith(item.to))?.label || '经营概览')
function logout() {
  auth.logout()
  router.push('/')
}
</script>

<template>
  <div class="workspace-shell admin-shell">
    <aside class="sidebar admin-sidebar"><RouterLink class="brand side-brand" to="/admin/dashboard"><span class="brand-mark dark-mark"><Star /></span><span>毛球管家 <small>ADMIN</small></span></RouterLink><div class="side-label">管理后台</div><nav class="side-nav"><RouterLink v-for="item in nav" :key="item.to" :to="item.to" :class="{ active: route.path.startsWith(item.to) }"><component :is="item.icon" />{{ item.label }}</RouterLink></nav><div class="admin-side-status"><span class="status-dot"></span><span>系统运行正常</span><small>数据同步于 10:24</small></div><button class="logout-button" type="button" @click="logout"><SwitchButton />退出后台</button></aside>
    <section class="workspace-main"><header class="workspace-header"><div><div class="eyebrow">STORE OPERATIONS / 2026</div><h1>{{ currentTitle }}</h1></div><div class="workspace-user"><el-button text :icon="Bell" aria-label="通知" @click="ElMessage.info('暂无新的经营提醒')" /><span class="avatar manager-avatar">林</span><div><strong>{{ auth.user?.name }}</strong><small>滨江旗舰店 · 店长</small></div></div></header><main class="workspace-content"><RouterView /></main></section>
  </div>
</template>
