<script setup>
import { ref } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import BrandMark from '../components/BrandMark.vue'
import { Close, Menu } from '@element-plus/icons-vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const mobileMenuOpen = ref(false)

function enterWorkspace() {
  if (!auth.isLoggedIn) {
    router.push('/login')
    return
  }
  router.push(auth.role === 'admin' ? '/admin/dashboard' : '/app/overview')
}

function quickBook() {
  if (!auth.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/app/appointments?book=1' } })
    return
  }
  router.push(auth.role === 'admin' ? '/admin/appointments' : { path: '/app/appointments', query: { book: '1' } })
}

function goToPromise() {
  closeMobileMenu()
  if (route.path === '/') {
    const el = document.querySelector('#promise')
    if (el) el.scrollIntoView({ behavior: 'smooth' })
  } else {
    router.push({ path: '/', hash: '#promise' })
  }
}

function closeMobileMenu() {
  mobileMenuOpen.value = false
}
</script>

<template>
  <div class="public-shell">
    <header class="site-header">
      <div class="container site-header-inner">
        <RouterLink class="brand" to="/">
          <BrandMark :size="34" />
          <span class="brand-name">毛球管家</span>
        </RouterLink>

        <nav class="desktop-nav" aria-label="主导航">
          <RouterLink to="/services">护理菜单</RouterLink>
          <RouterLink to="/stores">直营门店</RouterLink>
          <RouterLink to="/assistant">AI 管家</RouterLink>
          <a href="/#promise" @click.prevent="goToPromise">空间与做法</a>
        </nav>

        <div class="header-actions">
          <template v-if="!auth.isLoggedIn">
            <button type="button" class="header-text-btn" @click="router.push('/login')">登录</button>
            <el-button class="primary-button small-button" @click="quickBook">预约到店</el-button>
          </template>
          <template v-else-if="auth.role === 'admin'">
            <el-button class="primary-button small-button" @click="enterWorkspace">管理后台</el-button>
          </template>
          <template v-else>
            <button type="button" class="header-text-btn" @click="enterWorkspace">{{ auth.user?.name || '我的空间' }}</button>
            <el-button class="primary-button small-button" @click="quickBook">预约到店</el-button>
          </template>

          <el-button
            class="mobile-menu"
            text
            :icon="Menu"
            aria-label="打开菜单"
            @click="mobileMenuOpen = true"
          />
        </div>
      </div>
    </header>

    <transition name="menu-fade">
      <div v-if="mobileMenuOpen" class="mobile-nav-overlay" @click.self="closeMobileMenu">
        <nav class="mobile-nav-panel" aria-label="移动端导航">
          <div class="mobile-nav-head">
            <span class="brand"><BrandMark :size="30" /><span class="brand-name">毛球管家</span></span>
            <el-button text :icon="Close" aria-label="关闭菜单" @click="closeMobileMenu" />
          </div>
          <RouterLink to="/services" @click="closeMobileMenu">护理菜单</RouterLink>
          <RouterLink to="/stores" @click="closeMobileMenu">直营门店</RouterLink>
          <RouterLink to="/assistant" @click="closeMobileMenu">AI 管家</RouterLink>
          <a href="/#promise" @click.prevent="goToPromise">空间与做法</a>
          <a v-if="auth.isLoggedIn" href="#" @click.prevent="enterWorkspace(); closeMobileMenu()">
            {{ auth.role === 'admin' ? '进入管理后台' : '进入我的空间' }}
          </a>
          <div class="mobile-nav-footer">
            <el-button
              v-if="!auth.isLoggedIn"
              class="primary-button full-button"
              @click="router.push('/login'); closeMobileMenu()"
            >
              登录或注册
            </el-button>
            <el-button
              v-else
              class="primary-button full-button"
              @click="quickBook(); closeMobileMenu()"
            >
              {{ auth.role === 'admin' ? '查看排班' : '预约到店' }}
            </el-button>
          </div>
        </nav>
      </div>
    </transition>

    <main><RouterView /></main>

    <footer class="site-footer">
      <div class="container footer-inner">
        <div class="footer-col">
          <RouterLink class="brand" to="/">
            <BrandMark :size="32" />
            <span class="brand-name">毛球管家</span>
          </RouterLink>
          <p>在杭州运营的三家直营宠物洗护工作室，坚持低应激分区、明码标价与一宠一档记录。</p>
        </div>
        <nav class="footer-nav" aria-label="页脚导航">
          <RouterLink to="/services">护理菜单</RouterLink>
          <RouterLink to="/stores">直营门店</RouterLink>
          <RouterLink to="/assistant">AI 宠物管家</RouterLink>
          <a href="/#promise" @click.prevent="goToPromise">空间与做法</a>
          <a href="tel:057188882098">0571-8888-2098</a>
          <RouterLink to="/login">家长登录</RouterLink>
        </nav>
        <div class="footer-meta">
          <span>每日 09:00 – 19:00 营业</span>
          <span>杭州滨江 / 西湖 / 上城</span>
          <span>© 2026 毛球管家</span>
        </div>
      </div>
    </footer>
  </div>
</template>
