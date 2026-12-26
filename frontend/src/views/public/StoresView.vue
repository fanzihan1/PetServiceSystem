<script setup>
import { computed, onMounted } from 'vue'
import { Clock, Location, Phone, Star, User } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useStoresStore } from '../../stores/stores'
import { useAuthStore } from '../../stores/auth'

const storeStore = useStoresStore()
const auth = useAuthStore()
const router = useRouter()
const stores = computed(() => storeStore.items)

function photoForStore(store, index) {
  const name = store.name || ''
  if (name.includes('城西') || name.includes('生活')) return '/images/service-cat.jpg'
  if (name.includes('东站')) return '/images/service-paw.jpg'
  if (index % 3 === 1) return '/images/service-cat.jpg'
  if (index % 3 === 2) return '/images/service-paw.jpg'
  return '/images/service-spa.jpg'
}

onMounted(() => {
  storeStore.load().catch(() => {
    ElMessage.error('门店信息加载失败，请刷新重试')
  })
})

function book(store) {
  const target = { name: 'appointments', query: { book: '1', store: store.name } }
  if (!auth.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: router.resolve(target).fullPath } })
    return
  }
  if (auth.role === 'admin') {
    ElMessage.info('店长账号可前往后台「门店管理」调整营业参数与工位')
    router.push({ name: 'admin-stores' })
    return
  }
  router.push(target)
}
</script>

<template>
  <div class="public-page container">
    <div class="page-intro">
      <h1>杭州三家直营门店</h1>
      <p>每家门店均设犬猫分区与独立消杀台，营业时段内每 30 分钟实时更新工位余位。</p>
    </div>

    <div v-loading="storeStore.loading" class="store-showcase-grid">
      <article v-for="(store, idx) in stores" :key="store.id" class="store-showcase-card">
        <div class="store-photo-frame">
          <img :src="photoForStore(store, idx)" :alt="`${store.name}实景氛围`" />
          <span class="store-photo-chip">{{ store.distance || '同城直达' }}</span>
        </div>

        <div class="store-showcase-body">
          <div>
            <div style="display: flex; align-items: baseline; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 10px;">
              <h2 class="store-card-title">{{ store.name }}</h2>
              <span class="store-capacity-note">并行 {{ store.capacity }} 席，今日已约 {{ store.todayBookings }} 单</span>
            </div>
            <p class="store-desc">{{ store.description }}</p>
            <div class="store-meta-grid">
              <span><Location /> {{ store.address }}</span>
              <a v-if="store.phone" :href="`tel:${store.phone.replace(/-/g, '')}`">
                <Phone /> {{ store.phone }}
              </a>
              <span v-if="store.managerName"><User /> 店长：{{ store.managerName }}</span>
              <span><Clock /> 每日 {{ store.businessHours }}</span>
            </div>
          </div>

          <div class="store-showcase-footer">
            <div style="display: flex; align-items: center; gap: 12px; flex-wrap: wrap;">
              <span class="store-rating"><Star /> {{ store.rating.toFixed(1) }}</span>
              <span class="slot-pill">{{ store.slots }}</span>
            </div>
            <el-button class="primary-button small-button" @click="book(store)">
              预约此门店
            </el-button>
          </div>
        </div>
      </article>

      <el-empty v-if="!storeStore.loading && !stores.length" description="暂无营业中的门店" />
    </div>
  </div>
</template>

<style scoped>
.store-photo-frame {
  position: relative;
  height: 100%;
  min-height: 256px;
  background: var(--linen);
  overflow: hidden;
}
@media (max-width: 1060px) {
  .store-photo-frame {
    aspect-ratio: 16 / 10;
    height: auto;
    min-height: 220px;
  }
}
.store-photo-frame img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1);
}
.store-showcase-card:hover .store-photo-frame img {
  transform: scale(1.03);
}
.store-photo-chip {
  position: absolute;
  top: 14px;
  left: 14px;
  background: rgba(250, 250, 247, 0.94);
  color: var(--ink);
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 999px;
}
.store-card-title {
  font-family: var(--serif);
  font-size: 25px;
  font-weight: 600;
  margin: 0;
}
.store-capacity-note {
  font-size: 13px;
  color: var(--muted);
}
</style>
