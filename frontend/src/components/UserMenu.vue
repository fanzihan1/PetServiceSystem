<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowDown, ChatDotRound, House, SwitchButton, User } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const props = defineProps({
  subtitle: { type: String, default: '' },
  avatarClass: { type: String, default: '' },
  profilePath: { type: String, default: '' }
})

const auth = useAuthStore()
const router = useRouter()
const menuOpen = ref(false)
const menuRef = ref(null)

const initial = computed(() => auth.user?.name?.slice(0, 1) || (auth.role === 'admin' ? '管' : '宠'))
const displayRole = computed(() => props.subtitle || (auth.role === 'admin' ? '直营店长' : '宠物家长'))

function toggleMenu() { menuOpen.value = !menuOpen.value }
function closeMenu() { menuOpen.value = false }
function navigate(path) { closeMenu(); router.push(path) }
function handleLogout() { closeMenu(); auth.logout(); router.push('/') }
function handlePointerDown(event) { if (menuRef.value && !menuRef.value.contains(event.target)) closeMenu() }
function handleEsc(event) { if (event.key === 'Escape') closeMenu() }

onMounted(() => {
  document.addEventListener('pointerdown', handlePointerDown)
  document.addEventListener('keydown', handleEsc)
})
onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', handlePointerDown)
  document.removeEventListener('keydown', handleEsc)
})
</script>

<template>
  <div ref="menuRef" class="user-menu">
    <button
      class="workspace-user-trigger"
      type="button"
      aria-label="打开账户菜单"
      aria-haspopup="menu"
      :aria-expanded="menuOpen"
      @click="toggleMenu"
    >
      <span class="avatar" :class="avatarClass">{{ initial }}</span>
      <span class="workspace-user-info">
        <strong>{{ auth.user?.name || '毛球用户' }}</strong>
        <small>{{ displayRole }}</small>
      </span>
      <ArrowDown class="workspace-user-caret" />
    </button>

    <transition name="menu-fade">
      <div v-if="menuOpen" class="user-menu-panel" role="menu">
        <div class="user-menu-header">
          <strong>{{ auth.user?.name }}</strong>
          <span>{{ auth.user?.email }}</span>
        </div>
        <button v-if="profilePath" type="button" @click="navigate(profilePath)">
          <User /> 个人资料与密码
        </button>
        <button type="button" @click="navigate('/assistant')">
          <ChatDotRound /> AI 宠物管家
        </button>
        <button type="button" @click="navigate('/')">
          <House /> 返回前台首页
        </button>
        <button type="button" class="user-menu-logout" @click="handleLogout">
          <SwitchButton /> 退出登录
        </button>
      </div>
    </transition>
  </div>
</template>
