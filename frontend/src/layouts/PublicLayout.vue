<script setup>
import { ref } from 'vue'
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ArrowRight, Calendar, Close, Menu, Star, User } from '@element-plus/icons-vue'

const auth = useAuthStore()
const router = useRouter()
const mobileMenuOpen = ref(false)
function enterApp() {
  router.push(auth.role === 'admin' ? '/admin/dashboard' : auth.isLoggedIn ? '/app/overview' : '/login')
}
function closeMobileMenu() {
  mobileMenuOpen.value = false
}
</script>

<template>
  <div class="public-shell">
    <header class="site-header container">
      <RouterLink class="brand" to="/">
        <span class="brand-mark"><Star /></span>
        <span>毛球管家</span>
      </RouterLink>
      <nav class="desktop-nav">
        <RouterLink to="/services">服务项目</RouterLink>
        <RouterLink to="/stores">门店网络</RouterLink>
        <RouterLink to="/assistant">AI 问答</RouterLink>
        <RouterLink to="/#promise">我们的坚持</RouterLink>
      </nav>
      <div class="header-actions">
        <el-button v-if="!auth.isLoggedIn" text @click="router.push('/login')"><User /> 登录</el-button>
        <el-button v-else text @click="enterApp"><Calendar /> 我的预约</el-button>
        <el-button class="primary-button small-button" @click="enterApp">立即预约 <ArrowRight /></el-button>
        <el-button class="mobile-menu" text :icon="Menu" aria-label="打开菜单" @click="mobileMenuOpen = true" />
      </div>
    </header>
    <transition name="menu-fade">
      <div v-if="mobileMenuOpen" class="mobile-nav-overlay" @click.self="closeMobileMenu">
        <nav class="mobile-nav-panel">
          <div class="mobile-nav-head">
            <span class="brand"><span class="brand-mark"><Star /></span>毛球管家</span>
            <el-button text :icon="Close" aria-label="关闭菜单" @click="closeMobileMenu" />
          </div>
          <RouterLink to="/services" @click="closeMobileMenu">服务项目 <ArrowRight /></RouterLink>
          <RouterLink to="/stores" @click="closeMobileMenu">门店网络 <ArrowRight /></RouterLink>
          <RouterLink to="/assistant" @click="closeMobileMenu">AI 宠物顾问 <ArrowRight /></RouterLink>
          <RouterLink to="/#promise" @click="closeMobileMenu">我们的坚持 <ArrowRight /></RouterLink>
          <el-button v-if="!auth.isLoggedIn" class="primary-button full-button" @click="router.push('/register'); closeMobileMenu()">免费注册</el-button>
          <el-button v-else class="primary-button full-button" @click="enterApp(); closeMobileMenu()">进入我的空间</el-button>
        </nav>
      </div>
    </transition>
    <main><RouterView /></main>
    <footer class="site-footer">
      <div class="container footer-inner">
        <div><div class="brand footer-brand"><span class="brand-mark"><Star /></span>毛球管家</div><p>让每一次打理，都成为和毛孩子的亲密时光。</p></div>
        <div class="footer-links"><RouterLink to="/#promise">服务保障</RouterLink><RouterLink to="/services">护理项目</RouterLink><a href="tel:057188882098">联系客服</a></div>
        <small>© 2026 毛球管家 Pet Care</small>
      </div>
    </footer>
  </div>
</template>
