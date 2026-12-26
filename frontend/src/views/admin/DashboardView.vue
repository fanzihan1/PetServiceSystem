<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { init, use } from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../../services/api'
import { APPOINTMENT_STATUS_META } from '../../stores/appointments'

use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const router = useRouter()
const revenueChart = ref()
const bookingChart = ref()
const pieChart = ref()
const stats = ref(null)
const loading = ref(false)
const trendDays = ref(30)
const recentAppointments = ref([])
const allAppointments = ref([])
let charts = []

const statusConvert = {
  BOOKED: 'pending',
  CONFIRMED: 'confirmed',
  COMPLETED: 'completed',
  CANCELLED: 'cancelled',
  NO_SHOW: 'noshow'
}

const todayNumber = computed(() => stats.value?.todayAppointments || 0)
const completionRate = computed(() => `${(stats.value?.completionRate || 0).toFixed(1)}%`)

async function fetchStats() {
  const { data } = await api.get('/admin/stats', { params: { days: trendDays.value } })
  stats.value = data.data
  await nextTick()
  renderCharts()
}

onMounted(async () => {
  loading.value = true
  try {
    const [statsResult, appointmentsResult] = await Promise.all([
      api.get('/admin/stats', { params: { days: trendDays.value } }),
      api.get('/admin/appointments')
    ])
    stats.value = statsResult.data.data
    allAppointments.value = (appointmentsResult.data.data || []).map(normalizeAppointment)
    recentAppointments.value = allAppointments.value.slice(0, 5)
    await nextTick()
    renderCharts()
    window.addEventListener('resize', resizeCharts)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '经营数据加载失败')
  } finally { loading.value = false }
})

watch(trendDays, () => {
  fetchStats().catch(() => ElMessage.error('趋势切换失败'))
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  charts.forEach((chart) => chart.dispose())
})

function normalizeAppointment(item) {
  const date = new Date(item.scheduledAt)
  const pad = (v) => String(v).padStart(2, '0')
  const mappedKey = statusConvert[item.status] || 'pending'
  return {
    ...item,
    displayTime: `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`,
    meta: APPOINTMENT_STATUS_META[mappedKey] || APPOINTMENT_STATUS_META.pending
  }
}

function formatMoney(val) {
  const num = Number(val) || 0
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 0 })
}

function resizeCharts() { charts.forEach((chart) => chart.resize()) }
function trendValues(key) { return (stats.value?.[key] || []).map((item) => Number(item.value) || 0) }
function trendLabels(key) { return (stats.value?.[key] || []).map((item) => item.label) }

function exportReport() {
  const rows = [
    ['预约单号', '家长姓名', '联系电话', '宠物昵称', '护理项目', '预约门店', '到店时间', '状态', '金额(元)', '备注', '护理小结', '评分'],
    ...allAppointments.value.map((item) => [
      item.id, item.userName, item.userPhone || '', item.petName, item.serviceName, item.storeName,
      new Date(item.scheduledAt).toLocaleString('zh-CN'), item.meta.label, item.price,
      item.notes || '', item.groomerNote || '', item.rating ? `${item.rating}星` : ''
    ])
  ]
  const csv = rows.map((row) => row.map((cell) => `"${String(cell ?? '').replaceAll('"', '""')}"`).join(',')).join('\r\n')
  const url = URL.createObjectURL(new Blob([`\ufeff${csv}`], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = `毛球管家经营报表-${new Date().toISOString().slice(0, 10)}.csv`
  link.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出 CSV 报表')
}

function renderCharts() {
  if (!revenueChart.value || !bookingChart.value || !pieChart.value) return
  charts.forEach((chart) => chart.dispose())
  const text = '#5c6b65'
  const grid = { left: 8, right: 14, top: 16, bottom: 8, containLabel: true }
  const palette = ['#1e5c4a', '#e9b424', '#5c88b5', '#c86f60', '#709084', '#8b7355']

  const revenue = init(revenueChart.value)
  revenue.setOption({
    tooltip: { trigger: 'axis', formatter: (p) => `${p[0].axisValue}<br/>营收：<b>¥${p[0].value}</b>` },
    grid,
    xAxis: { type: 'category', data: trendLabels('revenueTrend'), axisLine: { lineStyle: { color: '#e2e0d8' } }, axisLabel: { color: text, fontSize: 11 } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1efe8' } }, axisLabel: { color: text, formatter: '¥{value}' } },
    series: [{
      data: trendValues('revenueTrend'),
      type: 'line',
      smooth: 0.35,
      symbol: 'circle',
      symbolSize: 7,
      lineStyle: { color: '#1e5c4a', width: 2.5 },
      itemStyle: { color: '#1e5c4a', borderColor: '#fff', borderWidth: 2 },
      areaStyle: { color: 'rgba(30, 92, 74, 0.09)' }
    }]
  })

  const bookings = init(bookingChart.value)
  bookings.setOption({
    tooltip: { trigger: 'axis', formatter: (p) => `${p[0].axisValue}<br/>有效预约：<b>${p[0].value} 单</b>` },
    grid,
    xAxis: { type: 'category', data: trendLabels('bookingsTrend'), axisLabel: { color: text, fontSize: 11 }, axisLine: { lineStyle: { color: '#e2e0d8' } } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f1efe8' } }, axisLabel: { color: text } },
    series: [{ data: trendValues('bookingsTrend'), type: 'bar', barMaxWidth: 20, itemStyle: { color: '#e9b424', borderRadius: [4, 4, 0, 0] } }]
  })

  const pie = init(pieChart.value)
  pie.setOption({
    tooltip: { trigger: 'item', formatter: '{b}：<b>{c} 单</b> ({d}%)' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, textStyle: { color: text, fontSize: 11 } },
    series: [{
      type: 'pie',
      radius: ['46%', '70%'],
      center: ['50%', '41%'],
      label: { show: false },
      data: (stats.value?.distribution || []).map((item, idx) => ({
        name: item.name,
        value: item.value,
        itemStyle: { color: palette[idx % palette.length] }
      }))
    }]
  })

  charts = [revenue, bookings, pie]
}
</script>

<template>
  <div v-loading="loading" class="dashboard-page">
    <div class="dashboard-topline">
      <h2>直营门店经营全景</h2>
      <div style="display: flex; gap: 10px; align-items: center;">
        <el-select v-model="trendDays" style="width: 126px;">
          <el-option label="近 7 天" :value="7" />
          <el-option label="近 14 天" :value="14" />
          <el-option label="近 30 天" :value="30" />
        </el-select>
        <el-button class="export-button" @click="exportReport">
          <Download /> 导出报表
        </el-button>
      </div>
    </div>

    <div class="admin-stats">
      <div class="admin-stat-card">
        <span>本月有效营收</span>
        <strong>¥{{ formatMoney(stats?.monthRevenue) }}</strong>
        <small>已完单实收 <b>¥{{ formatMoney(stats?.totalRevenue) }}</b></small>
      </div>
      <div class="admin-stat-card">
        <span>总预约单量</span>
        <strong>{{ stats?.totalAppointments ?? 0 }}</strong>
        <small>待确认 {{ stats?.bookedAppointments ?? 0 }} 单 <b>今日 {{ todayNumber }} 单</b></small>
      </div>
      <div class="admin-stat-card">
        <span>平均评分</span>
        <strong>{{ (stats?.averageRating ?? 4.9).toFixed(1) }}</strong>
        <small>完单率 {{ completionRate }} <b>{{ stats?.reviewCount ?? 0 }} 条评价</b></small>
      </div>
      <div class="admin-stat-card">
        <span>活跃消费家长</span>
        <strong>{{ stats?.activeCustomers ?? 0 }}</strong>
        <small>注册 {{ stats?.totalUsers ?? 0 }} 位 <b>宠物 {{ stats?.totalPets ?? 0 }} 只</b></small>
      </div>
    </div>

    <div class="chart-grid">
      <section class="chart-card">
        <div class="chart-heading">
          <div>
            <span>营业额走势（近 {{ trendDays }} 天）</span>
            <strong>¥{{ formatMoney(stats?.monthRevenue) }} <small>本月有效额</small></strong>
          </div>
        </div>
        <div ref="revenueChart" class="chart"></div>
      </section>

      <section class="chart-card">
        <div class="chart-heading">
          <div>
            <span>每日到店单量（近 {{ trendDays }} 天）</span>
            <strong>{{ todayNumber }} <small>今日预约</small></strong>
          </div>
        </div>
        <div ref="bookingChart" class="chart"></div>
      </section>

      <section class="chart-card pie-card">
        <div class="chart-heading">
          <div>
            <span>项目点单分布</span>
            <strong>{{ stats?.distribution?.length ?? 0 }} <small>项服务</small></strong>
          </div>
        </div>
        <div ref="pieChart" class="chart pie-chart"></div>
      </section>
    </div>

    <div class="dashboard-bottom">
      <section class="recent-panel">
        <div class="section-title">
          <h2>最新预约</h2>
          <RouterLink to="/admin/appointments" class="quiet-link">排班管理</RouterLink>
        </div>

        <div v-for="item in recentAppointments" :key="item.id" class="feed-row" @click="router.push('/admin/appointments')">
          <span class="pet-monogram" :class="{ 'is-cat': item.petSpecies?.includes('猫') }" style="width: 38px; height: 38px; font-size: 16px;">
            {{ (item.petName || '宠').slice(0, 1) }}
          </span>
          <div>
            <strong>{{ item.petName }}（{{ item.serviceName }}，¥{{ item.price }}）</strong>
            <small>{{ item.userName }}，{{ item.storeName }}，{{ item.displayTime }}</small>
          </div>
          <span :class="['status-pill', item.meta.pillClass]">{{ item.meta.label }}</span>
        </div>
        <el-empty v-if="!recentAppointments.length" description="暂无预约动态" />
      </section>

      <section class="today-panel">
        <div style="font-size: 13px; color: var(--muted); font-weight: 500;">整体履约完单率</div>
        <div class="today-number">{{ completionRate }}</div>
        <div class="progress-line"><span :style="{ width: completionRate }"></span></div>
        <p>已建档宠物 {{ stats?.totalPets ?? 0 }} 只，累计完成洗护 {{ stats?.completedAppointments ?? 0 }} 单。</p>

        <div style="font-size: 13px; color: var(--muted); margin-top: 12px; font-weight: 500;">各门店累计接单</div>
        <div class="store-dist-list">
          <div v-for="st in (stats?.storeDistribution || [])" :key="st.name" class="store-dist-row">
            <span>{{ st.name }}</span>
            <strong>{{ st.value }} 单</strong>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>
