<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Clock, Location, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
import { useAppointmentsStore } from '../../stores/appointments'
import { usePetsStore } from '../../stores/pets'

const auth = useAuthStore()
const appointments = useAppointmentsStore()
const petsStore = usePetsStore()
const router = useRouter()
const next = computed(() => appointments.upcoming[0] || null)
const completedCount = computed(() => appointments.items.filter((item) => item.status === 'completed').length)

onMounted(async () => {
  try {
    await Promise.all([appointments.loadMine(), petsStore.load()])
  } catch {
    ElMessage.error('概览数据加载失败')
  }
})
</script>

<template>
  <div class="overview-page">
    <section class="welcome-banner">
      <div>
        <div class="eyebrow accent-eyebrow">PERSONAL SPACE</div>
        <h2>下午好，{{ auth.user?.name }} <span>✦</span></h2>
        <p>今天也要和毛孩子好好相处。</p>
      </div>
      <el-button class="primary-button" @click="router.push('/app/appointments')">预约护理 <Plus /></el-button>
    </section>

    <div class="stats-row">
      <div class="mini-stat">
        <span>我的毛孩子</span>
        <strong>{{ petsStore.count }} <small>位</small></strong>
        <b class="stat-icon green">🐾</b>
      </div>
      <div class="mini-stat">
        <span>累计护理次数</span>
        <strong>{{ completedCount }} <small>次</small></strong>
        <b class="stat-icon orange">✦</b>
      </div>
      <div class="mini-stat">
        <span>预约记录</span>
        <strong>{{ appointments.items.length }} <small>笔</small></strong>
        <b class="stat-icon blue">↗</b>
      </div>
    </div>

    <div class="content-grid">
      <section class="content-section">
        <div class="section-title">
          <div>
            <div class="eyebrow">NEXT APPOINTMENT</div>
            <h2>下一次见面</h2>
          </div>
          <RouterLink to="/app/appointments" class="text-link">全部预约 <ArrowRight /></RouterLink>
        </div>
        <div v-if="next" class="next-appointment">
          <div class="appointment-date">
            <strong>{{ next.date.slice(8) }}</strong>
            <span>{{ next.date.slice(5, 7) }} 月<br />{{ next.date.slice(0, 4) }}</span>
          </div>
          <div class="appointment-info">
            <div :class="['status-pill', next.status]">{{ next.status === 'pending' ? '待确认' : '已确认' }}</div>
            <h3>{{ next.type }}</h3>
            <p><span>🐾 {{ next.pet }}</span><span><Clock /> {{ next.time }} · 约 {{ next.price }} 元</span></p>
            <p><Location /> {{ next.store }}</p>
          </div>
          <el-button text class="arrow-button" @click="router.push('/app/appointments')"><ArrowRight /></el-button>
        </div>
        <el-empty v-else description="暂无待处理预约" />
      </section>

      <section class="content-section">
        <div class="section-title">
          <div>
            <div class="eyebrow">MY PETS</div>
            <h2>我的毛孩子</h2>
          </div>
          <RouterLink to="/app/pets" class="text-link">管理档案 <ArrowRight /></RouterLink>
        </div>
        <div class="pet-cards">
          <div v-for="pet in petsStore.items" :key="pet.id" class="pet-card">
            <div class="pet-avatar">{{ pet.avatar }}</div>
            <div>
              <strong>{{ pet.name }}</strong>
              <span>{{ pet.breed }} · {{ pet.age }}</span>
            </div>
            <ArrowRight />
          </div>
        </div>
      </section>
    </div>
  </div>
</template>
