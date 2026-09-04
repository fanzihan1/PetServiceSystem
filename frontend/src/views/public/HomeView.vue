<script setup>
import { computed, onMounted } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowRight, Check, Clock, Location, Star } from '@element-plus/icons-vue'
import { useAuthStore } from '../../stores/auth'
import { useServicesStore } from '../../stores/services'
import { useStoresStore } from '../../stores/stores'

const router = useRouter()
const auth = useAuthStore()
const serviceStore = useServicesStore()
const storesStore = useStoresStore()
const services = computed(() => serviceStore.activeServices.slice(0, 3))
const stores = computed(() => storesStore.items)

onMounted(() => {
  Promise.allSettled([serviceStore.load(), storesStore.load()])
})

function book() {
  router.push(auth.isLoggedIn ? '/app/appointments' : '/login')
}
</script>

<template>
  <section class="home-hero">
    <div class="container hero-grid">
      <div class="hero-copy">
        <div class="eyebrow accent-eyebrow">PET CARE, MADE GENTLE</div>
        <h1>毛球管家</h1>
        <p class="hero-subtitle">懂毛孩子的专业护理服务</p>
        <p>从洗护、造型到日常健康建议，为每一位家庭成员提供安心、透明、有温度的照护体验。</p>
        <div class="hero-actions">
          <el-button class="primary-button" @click="book">预约护理 <ArrowRight /></el-button>
          <RouterLink class="text-link" to="/services">了解服务 <ArrowRight /></RouterLink>
          <RouterLink class="text-link" to="/assistant">AI 宠物顾问 <ArrowRight /></RouterLink>
        </div>
        <div class="trust-row">
          <span><Check /> 专业美容师</span>
          <span><Check /> 全程可视</span>
          <span><Check /> 会员专属档案</span>
        </div>
      </div>
      <div class="hero-visual" aria-label="毛球管家服务数据">
        <div class="image-tag"><Star /> 4.9 用户好评</div>
        <div class="float-stat"><strong>12,680+</strong><span>次安心护理</span></div>
      </div>
    </div>
  </section>
  <section class="section-band">
    <div class="container">
      <div class="section-heading">
        <div>
          <div class="eyebrow">OUR SERVICES</div>
          <h2>今天，想让毛孩子<br />享受哪种宠爱？</h2>
        </div>
        <RouterLink class="text-link" to="/services">查看全部服务 <ArrowRight /></RouterLink>
      </div>
      <div class="service-grid">
        <article v-for="service in services" :key="service.id" class="service-card">
          <div class="service-number">0{{ service.id }}</div>
          <div class="service-icon" :style="{ background: service.color }">✦</div>
          <div class="service-content">
            <span>{{ service.category }}</span>
            <h3>{{ service.name }}</h3>
            <p>{{ service.description }}</p>
            <div class="card-meta">
              <b>¥{{ service.price }}</b>
              <small><Clock /> {{ service.duration }}</small>
            </div>
          </div>
        </article>
      </div>
    </div>
  </section>
  <section id="promise" class="promise-band">
    <div class="container promise-grid">
      <div>
        <div class="eyebrow">WHY MAOQIU CARE</div>
        <h2>我们在意的，<br /><em>是毛孩子的感受。</em></h2>
      </div>
      <div class="promise-list">
        <div>
          <span>01</span>
          <strong>透明可见</strong>
          <p>护理过程全程可视，价格与项目清清楚楚。</p>
        </div>
        <div>
          <span>02</span>
          <strong>懂得个性</strong>
          <p>每只毛孩子都有专属护理档案，记住它的小习惯。</p>
        </div>
        <div>
          <span>03</span>
          <strong>安心相伴</strong>
          <p>专业培训的美容师，用耐心换取每一次信任。</p>
        </div>
      </div>
    </div>
  </section>
  <section class="section-band store-preview">
    <div class="container">
      <div class="section-heading">
        <div>
          <div class="eyebrow">FIND US</div>
          <h2>离你最近的安心门店</h2>
        </div>
        <RouterLink class="text-link" to="/stores">查看门店地图 <ArrowRight /></RouterLink>
      </div>
      <div class="store-strip">
        <div v-for="store in stores" :key="store.id" class="store-item">
          <div class="store-icon"><Location /></div>
          <div>
            <strong>{{ store.name }}</strong>
            <p>{{ store.address }}</p>
          </div>
          <span>{{ store.distance }}</span>
        </div>
      </div>
    </div>
  </section>
</template>
