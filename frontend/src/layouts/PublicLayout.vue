<script setup>
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ArrowRight, Calendar, Menu, Star, User } from '@element-plus/icons-vue'

const auth = useAuthStore()
const router = useRouter()
function enterApp() {
  router.push(auth.role === 'admin' ? '/admin/dashboard' : auth.isLoggedIn ? '/app/overview' : '/login')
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
        <RouterLink to="/#promise">我们的坚持</RouterLink>
      </nav>
      <div class="header-actions">
        <el-button v-if="!auth.isLoggedIn" text @click="router.push('/login')"><User /> 登录</el-button>
        <el-button v-else text @click="enterApp"><Calendar /> 我的预约</el-button>
        <el-button class="primary-button small-button" @click="enterApp">立即预约 <ArrowRight /></el-button>
        <el-button class="mobile-menu" text :icon="Menu" aria-label="打开菜单" />
      </div>
    </header>
    <main><RouterView /></main>
    <footer class="site-footer">
      <div class="container footer-inner">
        <div><div class="brand footer-brand"><span class="brand-mark"><Star /></span>毛球管家</div><p>让每一次打理，都成为和毛孩子的亲密时光。</p></div>
        <div class="footer-links"><span>关于我们</span><span>服务保障</span><span>联系客服</span></div>
        <small>© 2026 毛球管家 Pet Care</small>
      </div>
    </footer>
  </div>
</template>
