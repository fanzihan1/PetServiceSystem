<script setup>
import { computed, onMounted } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
import { useServicesStore } from '../../stores/services'
import { useStoresStore } from '../../stores/stores'
import { useAppointmentsStore } from '../../stores/appointments'
import ServiceArtwork from '../../components/ServiceArtwork.vue'

const router = useRouter()
const auth = useAuthStore()
const serviceStore = useServicesStore()
const storesStore = useStoresStore()
const appointmentsStore = useAppointmentsStore()

const featuredServices = computed(() => {
  const active = serviceStore.activeServices
  const popular = active.filter((s) => s.popular)
  return (popular.length >= 4 ? popular : active).slice(0, 4)
})
const stores = computed(() => storesStore.items)
const recentReviews = computed(() => appointmentsStore.reviews.slice(0, 3))

const avgStoreRating = computed(() => {
  if (!stores.value.length) return '4.9'
  const sum = stores.value.reduce((acc, s) => acc + (Number(s.rating) || 4.9), 0)
  return (sum / stores.value.length).toFixed(1)
})

const totalTodaySummary = computed(() => {
  if (!stores.value.length) return '三家直营门店可约'
  const openStores = stores.value.filter((s) => s.active).length
  return `${openStores} 家直营门店开放预约`
})

onMounted(() => {
  Promise.allSettled([
    serviceStore.load(),
    storesStore.load(),
    appointmentsStore.fetchPublicReviews()
  ])
})

function handleBook(query = { book: '1' }) {
  if (!auth.isLoggedIn) {
    const redirect = router.resolve({ name: 'appointments', query }).fullPath
    router.push({ name: 'login', query: { redirect } })
    return
  }
  if (auth.role === 'admin') {
    ElMessage.info('当前为店长账号，已跳转至预约排班')
    router.push({ name: 'admin-appointments' })
    return
  }
  router.push({ name: 'appointments', query })
}
</script>

<template>
  <!-- Hero: asymmetric sunlit portrait lookbook -->
  <section class="atelier-hero">
    <div class="container atelier-hero-grid">
      <div class="atelier-hero-copy">
        <h1>把每一次洗护，变成毛孩子喜欢的出门日</h1>
        <p class="atelier-hero-lead">
          无麻醉低应激猫房、全景透明洗护台、草本温润洗浴配方。每次护理后留存一份美容师小结，让下一次见面更懂它。
        </p>

        <div class="atelier-hero-actions">
          <el-button class="primary-button" @click="handleBook({ book: '1' })">
            预约到店洗护
          </el-button>
          <RouterLink class="quiet-link" to="/services">浏览服务与价格</RouterLink>
          <RouterLink class="quiet-link" to="/assistant">咨询 AI 管家</RouterLink>
        </div>

        <div class="atelier-hero-facts" aria-label="门店核心标准">
          <span><i class="fact-dot"></i>全程透明可视</span>
          <span><i class="fact-dot"></i>犬猫分区独立操作</span>
          <span><i class="fact-dot"></i>一客一臭氧消毒</span>
        </div>
      </div>

      <div class="atelier-portrait-stage">
        <div class="portrait-offset-slab" aria-hidden="true"></div>
        <div class="portrait-frame">
          <img src="/images/hero-dog.jpg" alt="叼着白色郁金香的金毛犬" />
        </div>
        <div class="hero-live-ticket">
          <div class="hero-live-ticket-top">
            <span class="live-pulse"></span>
            <span>每日 09:00 – 19:00</span>
          </div>
          <strong class="tabular">口碑 {{ avgStoreRating }} / 5.0</strong>
          <span>{{ totalTodaySummary }}</span>
        </div>
      </div>
    </div>
  </section>

  <!-- Band 2: Editorial Service Menu ledger on warm linen -->
  <section class="menu-band">
    <div class="container">
      <div class="band-head">
        <div>
          <h2>常选护理菜单</h2>
          <p class="band-head-desc">每项服务明码标价，点击即可带着对应项目直达预约排班。</p>
        </div>
        <RouterLink class="quiet-link" to="/services">
          查看全部 {{ serviceStore.activeServices.length || '' }} 项服务
        </RouterLink>
      </div>

      <div v-loading="serviceStore.loading" class="menu-ledger">
        <article
          v-for="(service, idx) in featuredServices"
          :key="service.id"
          class="menu-ledger-row"
          role="button"
          tabindex="0"
          @click="handleBook({ book: '1', serviceId: service.id })"
          @keydown.enter="handleBook({ book: '1', serviceId: service.id })"
        >
          <ServiceArtwork :name="service.name" :category="service.category" />

          <div class="menu-row-body">
            <h3>
              {{ service.name }}
              <span v-if="idx === 0" class="hot-badge">常约推荐</span>
            </h3>
            <p>{{ service.description }}</p>
            <div class="menu-row-tags">
              <span class="cat-label">{{ service.category }}</span>
              <span>点击直接预约该时段</span>
            </div>
          </div>

          <div class="menu-row-price">
            <strong>¥{{ service.price }}</strong>
            <span>约 {{ service.durationMinutes }} 分钟</span>
          </div>
        </article>
      </div>
    </div>
  </section>

  <!-- Band 3: Studio craft photo showcase + unnumbered tenets -->
  <section id="promise" class="studio-story-band">
    <div class="container story-grid">
      <div class="story-photo-pair">
        <div class="story-photo-main">
          <img src="/images/service-spa.jpg" alt="围着白色华夫格浴巾享受草本SPA浴的柯基犬" />
        </div>
        <div class="story-photo-sub">
          <img src="/images/service-paw.jpg" alt="放在亚麻巾上的犬爪护理与瓷罐护爪膏" />
        </div>
      </div>

      <div class="story-copy">
        <h2>我们只在意一件事：<br />让毛孩子感到安心</h2>
        <p>不做流水线催促与强行保定。每家工作室保留充足工位间隔，把吹风分贝、水温与气味控制在它们更放松的范围里。</p>

        <div class="tenet-list">
          <div class="tenet-item">
            <strong>透明无盲区</strong>
            <p>洗浴、吹干、修剪全部在透明玻璃操作区内完成，价格与耗材清单提前列清，没有隐形加价。</p>
          </div>
          <div class="tenet-item">
            <strong>记得小脾气</strong>
            <p>怕高档风力、耳道敏感还是喜欢冻干奖励，每次服务小结都会同步到宠物档案，AI 管家也能按它的习惯给建议。</p>
          </div>
          <div class="tenet-item">
            <strong>独立消杀</strong>
            <p>猫咪拥有独立静谧护理舱，剪刀、排梳与浴缸坚持一宠一消杀，用医疗级标准守住每一次到店。</p>
          </div>
        </div>
      </div>
    </div>
  </section>

  <!-- Band 4: Verified Customer Pull-Quotes on deep spruce ink -->
  <section v-if="recentReviews.length" class="quotes-band">
    <div class="container">
      <div class="band-head" style="margin-bottom: 24px;">
        <div>
          <h2>听听刚接回毛孩子的家长怎么说</h2>
          <p class="band-head-desc">仅展示已完成到店洗护的真实订单评价。</p>
        </div>
      </div>

      <div class="quotes-grid">
        <article v-for="rev in recentReviews" :key="rev.appointmentId" class="quote-item">
          <div>
            <div class="quote-stars" :aria-label="`${rev.rating} 星评价`">
              {{ '★'.repeat(rev.rating) }}{{ '☆'.repeat(5 - rev.rating) }}
            </div>
            <blockquote>“{{ rev.comment }}”</blockquote>
          </div>

          <div class="quote-meta">
            <span>
              <strong>{{ rev.customerName }}</strong>（{{ rev.petName }}）
            </span>
            <span>{{ rev.storeName }}</span>
          </div>
        </article>
      </div>
    </div>
  </section>

  <!-- Band 5: Direct Stores horizontal architectural directory -->
  <section class="stores-directory-band">
    <div class="container">
      <div class="band-head">
        <div>
          <h2>杭州三家直营门店</h2>
          <p class="band-head-desc">实时同步各门店今日工位余位，选一家离你最近的即可预约。</p>
        </div>
        <RouterLink class="quiet-link" to="/stores">查看门店详情</RouterLink>
      </div>

      <div v-loading="storesStore.loading" class="store-ledger">
        <div
          v-for="store in stores"
          :key="store.id"
          class="store-ledger-row"
          role="button"
          tabindex="0"
          @click="handleBook({ book: '1', store: store.name })"
          @keydown.enter="handleBook({ book: '1', store: store.name })"
        >
          <div class="store-ledger-name">{{ store.name }}</div>
          <div class="store-ledger-addr">
            <strong>{{ store.address }}</strong>
            <span>营业时间 {{ store.businessHours }}，并行工位 {{ store.capacity }} 席</span>
          </div>
          <div class="store-ledger-dist">{{ store.distance }}</div>
          <div><span class="slot-pill">{{ store.slots }}</span></div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.story-photo-pair {
  display: grid;
  gap: 18px;
}
.story-photo-main {
  border-radius: 20px;
  overflow: hidden;
  aspect-ratio: 4 / 3;
  background: var(--linen);
}
.story-photo-main img,
.story-photo-sub img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.story-photo-sub {
  width: 68%;
  margin-left: auto;
  margin-top: -68px;
  border-radius: 16px;
  overflow: hidden;
  aspect-ratio: 16 / 10;
  border: 6px solid var(--chalk);
  box-shadow: var(--shadow-float);
  background: var(--linen);
}
@media (max-width: 768px) {
  .story-photo-sub {
    width: 82%;
    margin-top: -42px;
  }
}
</style>
