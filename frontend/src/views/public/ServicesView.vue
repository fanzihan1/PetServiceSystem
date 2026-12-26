<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Check, Clock, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useServicesStore } from '../../stores/services'
import { useAuthStore } from '../../stores/auth'
import ServiceArtwork from '../../components/ServiceArtwork.vue'

const router = useRouter()
const auth = useAuthStore()
const serviceStore = useServicesStore()

const activeCategory = ref('全部')
const keyword = ref('')
const sortBy = ref('recommended')

const categories = computed(() => {
  const set = new Set(serviceStore.activeServices.map((s) => s.category))
  return ['全部', ...Array.from(set)]
})

const filteredServices = computed(() => {
  const q = keyword.value.trim().toLowerCase()
  let list = serviceStore.activeServices.filter((s) => {
    const matchCat = activeCategory.value === '全部' || s.category === activeCategory.value
    const matchKw = !q || [s.name, s.description, s.category].some((f) => (f || '').toLowerCase().includes(q))
    return matchCat && matchKw
  })

  if (sortBy.value === 'price-asc') {
    list = [...list].sort((a, b) => a.price - b.price)
  } else if (sortBy.value === 'duration-asc') {
    list = [...list].sort((a, b) => a.durationMinutes - b.durationMinutes)
  } else {
    list = [...list].sort((a, b) => Number(b.popular) - Number(a.popular) || a.price - b.price)
  }
  return list
})

function perksFor(category = '') {
  if (category.includes('猫')) {
    return ['独立低应激猫房', '费洛蒙舒缓', '无麻醉轻柔洗护', '护理小结记录']
  }
  if (category.includes('造型')) {
    return ['按骨相定制手剪', '含基础氨基酸洗护', '足底与甲缘修整', '复洗建议']
  }
  if (category.includes('SPA')) {
    return ['植物精油微泡浴', '亮泽被毛养护', '敏感肌舒缓', '护爪膏滋润']
  }
  return ['一宠一消毒工位', '恒温柔风吹干', '耳道与甲缘清洁', '护理档案同步']
}

onMounted(() => {
  serviceStore.load().catch(() => {
    ElMessage.error('护理菜单加载失败，请刷新重试')
  })
})

function book(service) {
  const target = { name: 'appointments', query: { book: '1', serviceId: service.id } }
  if (!auth.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: router.resolve(target).fullPath } })
    return
  }
  if (auth.role === 'admin') {
    ElMessage.info('店长账号可前往后台「护理菜单」编辑价格与时长')
    router.push({ name: 'admin-services' })
    return
  }
  router.push(target)
}
</script>

<template>
  <div class="public-page container">
    <div class="page-intro">
      <h1>护理菜单与透明定价</h1>
      <p>把日常洗护、手工造型与猫咪低应激专席拆解成清晰的套餐。选定项目后即可查看对应门店的实时可约时段。</p>
    </div>

    <div class="filter-bar">
      <div class="category-pills">
        <button
          v-for="cat in categories"
          :key="cat"
          type="button"
          class="category-pill"
          :class="{ active: activeCategory === cat }"
          @click="activeCategory = cat"
        >
          {{ cat }}
        </button>
      </div>

      <div class="filter-controls">
        <el-input
          v-model="keyword"
          placeholder="搜索项目或功效"
          :prefix-icon="Search"
          clearable
          style="width: 210px"
        />
        <el-select v-model="sortBy" style="width: 145px">
          <el-option label="推荐排序" value="recommended" />
          <el-option label="价格从低到高" value="price-asc" />
          <el-option label="耗时最短" value="duration-asc" />
        </el-select>
      </div>
    </div>

    <div v-loading="serviceStore.loading" class="service-catalog-list">
      <article v-for="service in filteredServices" :key="service.id" class="service-catalog-row">
        <ServiceArtwork :name="service.name" :category="service.category" />

        <div class="service-catalog-body">
          <div style="display: flex; align-items: center; gap: 8px; flex-wrap: wrap;">
            <span class="cat-label">{{ service.category }}</span>
            <span v-if="service.popular" class="hot-badge">热门</span>
          </div>
          <h2>{{ service.name }}</h2>
          <p>{{ service.description }}</p>
          <div class="perk-list">
            <span v-for="perk in perksFor(service.category)" :key="perk">
              <Check /> {{ perk }}
            </span>
          </div>
        </div>

        <div class="service-catalog-aside">
          <strong>¥{{ service.price }}</strong>
          <span class="duration-line">
            <Clock /> 约 {{ service.durationMinutes }} 分钟
          </span>
          <el-button class="primary-button small-button" @click="book(service)">
            预约此项
          </el-button>
        </div>
      </article>

      <el-empty v-if="!serviceStore.loading && !filteredServices.length" description="没有匹配的护理项目，换个分类或关键词试试">
        <el-button class="secondary-button small-button" @click="activeCategory = '全部'; keyword = ''">重置筛选</el-button>
      </el-empty>
    </div>
  </div>
</template>
