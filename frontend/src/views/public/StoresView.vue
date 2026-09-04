<script setup>
import { computed, onMounted } from 'vue'
import { ArrowRight, Location, Phone, Star } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useStoresStore } from '../../stores/stores'
import { useAuthStore } from '../../stores/auth'

const storeStore = useStoresStore()
const auth = useAuthStore()
const router = useRouter()
const stores = computed(() => storeStore.items)

onMounted(() => {
  storeStore.load()
})

function book(store) {
  const target = { name: 'appointments', query: { store: store.name } }
  router.push(auth.isLoggedIn ? target : { name: 'login', query: { redirect: router.resolve(target).fullPath } })
}
</script>

<template>
  <div class="public-page container">
    <div class="page-intro compact-intro">
      <div class="eyebrow">OUR LOCATIONS</div>
      <h1>找到你的<br /><em>附近门店。</em></h1>
      <p>每家门店都配备独立护理区与经验美容师，期待和你们见面。</p>
    </div>
    <div v-loading="storeStore.loading" class="store-list">
      <article v-for="store in stores" :key="store.id" class="store-card">
        <div class="map-placeholder">
          <Location />
          <span>{{ store.distance }}</span>
        </div>
        <div class="store-card-body">
          <div>
            <div class="eyebrow">毛球管家 · 杭州</div>
            <h2>{{ store.name }}</h2>
            <p><Location />{{ store.address }}</p>
            <p><Phone />{{ store.phone }}</p>
          </div>
          <div class="store-rating">
            <Star /> {{ store.rating }}
            <small>{{ store.slots }}</small>
          </div>
          <el-button class="primary-button small-button store-book-button" @click="book(store)">预约到店 <ArrowRight /></el-button>
        </div>
      </article>
      <el-empty v-if="!storeStore.loading && !stores.length" description="暂无营业门店" />
    </div>
  </div>
</template>
