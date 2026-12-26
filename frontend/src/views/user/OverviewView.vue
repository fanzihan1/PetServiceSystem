<script setup>
import { computed, onMounted } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowRight, Clock, Location } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
import { useAppointmentsStore, APPOINTMENT_STATUS_META } from '../../stores/appointments'
import { usePetsStore } from '../../stores/pets'

const auth = useAuthStore()
const appointments = useAppointmentsStore()
const petsStore = usePetsStore()
const router = useRouter()

const greetingPrefix = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 11) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const next = computed(() => appointments.upcoming[0] || null)
const completedCount = computed(() => appointments.items.filter((item) => item.status === 'completed').length)
const latestCareReport = computed(() =>
  appointments.items.find((item) => item.status === 'completed' && item.groomerNote) || null
)

function statusMeta(status) {
  return APPOINTMENT_STATUS_META[status] || APPOINTMENT_STATUS_META.pending
}

function isCat(species = '') {
  return species.includes('猫') || species.toLowerCase().includes('cat')
}

onMounted(async () => {
  try {
    await Promise.all([appointments.loadMine(), petsStore.load()])
  } catch {
    ElMessage.error('空间数据加载失败，请刷新重试')
  }
})
</script>

<template>
  <div v-loading="appointments.loading || petsStore.loading" class="overview-page">
    <section class="welcome-banner">
      <div>
        <h2>{{ greetingPrefix }}，{{ auth.user?.name || '宠物家长' }}</h2>
        <p>在这里查看近期到店排期、美容师护理小结和宠物档案。</p>
      </div>
      <div style="display: flex; gap: 10px; flex-wrap: wrap;">
        <el-button class="secondary-button small-button" @click="router.push('/assistant')">
          问 AI 管家
        </el-button>
        <el-button class="primary-button small-button" @click="router.push({ path: '/app/appointments', query: { book: '1' } })">
          预约洗护
        </el-button>
      </div>
    </section>

    <div class="stats-row">
      <div class="mini-stat">
        <span>已建档毛孩子</span>
        <strong>{{ petsStore.count }}<small>位</small></strong>
      </div>
      <div class="mini-stat">
        <span>已完成洗护</span>
        <strong>{{ completedCount }}<small>次</small></strong>
      </div>
      <div class="mini-stat">
        <span>待到店预约</span>
        <strong>{{ appointments.upcoming.length }}<small>笔（累计 {{ appointments.items.length }} 笔）</small></strong>
      </div>
    </div>

    <div class="content-grid">
      <section class="content-section">
        <div class="section-title">
          <h2>近期到店安排</h2>
          <RouterLink to="/app/appointments" class="quiet-link">全部预约</RouterLink>
        </div>

        <div v-if="next" class="next-appointment">
          <div class="appointment-date">
            <strong>{{ next.date.slice(8) }}</strong>
            <span>{{ next.date.slice(0, 4) }}年{{ next.date.slice(5, 7) }}月</span>
          </div>
          <div class="appointment-info">
            <span :class="['status-pill', statusMeta(next.status).pillClass]">
              {{ statusMeta(next.status).label }}
            </span>
            <h3>{{ next.type }}（{{ next.pet }}）</h3>
            <p>
              <span><Clock /> {{ next.time }}，约 {{ next.durationMinutes }} 分钟</span>
              <span class="tabular">¥{{ next.price }}</span>
            </p>
            <p><span><Location /> {{ next.store }}</span></p>
          </div>
          <el-button text @click="router.push('/app/appointments')" aria-label="查看预约详情">
            <ArrowRight />
          </el-button>
        </div>

        <div v-else class="care-report-box" style="padding: 28px 24px;">
          <p style="margin-bottom: 14px;">目前没有待到店的预约，随时可以选一家门店预约洗护。</p>
          <el-button class="primary-button small-button" @click="router.push({ path: '/app/appointments', query: { book: '1' } })">
            新建预约
          </el-button>
        </div>

        <div v-if="latestCareReport" class="care-report-box">
          <strong>最近护理小结（{{ latestCareReport.pet }}，{{ latestCareReport.date }} {{ latestCareReport.type }}）</strong>
          <p>{{ latestCareReport.groomerNote }}</p>
        </div>
      </section>

      <section class="content-section">
        <div class="section-title">
          <h2>我的毛孩子</h2>
          <RouterLink to="/app/pets" class="quiet-link">管理档案</RouterLink>
        </div>

        <div v-if="petsStore.items.length" class="pet-cards">
          <div
            v-for="pet in petsStore.items"
            :key="pet.id"
            class="pet-card"
            role="button"
            tabindex="0"
            @click="router.push('/app/pets')"
            @keydown.enter="router.push('/app/pets')"
          >
            <div class="pet-monogram" :class="{ 'is-cat': isCat(pet.species) }">
              {{ (pet.name || '宠').slice(0, 1) }}
            </div>
            <div>
              <strong>{{ pet.name }}</strong>
              <span>{{ [pet.breed || pet.species, pet.age, pet.weight].filter(Boolean).join('，') }}</span>
            </div>
            <ArrowRight />
          </div>
        </div>

        <div v-else class="care-report-box" style="padding: 28px 24px;">
          <p style="margin-bottom: 14px;">还没有创建宠物档案，记录它的品种和习惯会让洗护更顺畅。</p>
          <el-button class="primary-button small-button" @click="router.push('/app/pets')">
            添加档案
          </el-button>
        </div>
      </section>
    </div>
  </div>
</template>
