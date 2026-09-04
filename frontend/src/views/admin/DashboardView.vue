<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { init, use } from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { ArrowUp, Calendar, CircleCheck, Download, Money, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../../services/api'

use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const revenueChart = ref()
const bookingChart = ref()
const pieChart = ref()
const stats = ref(null)
const recentAppointments = ref([])
const allAppointments = ref([])
let charts = []

const statusMap = {
  pending: ['待确认', 'pending'],
  confirmed: ['已确认', 'confirmed'],
  completed: ['已完成', 'completed'],
  cancelled: ['已取消', 'cancelled'],
  BOOKED: ['待确认', 'pending'],
  CONFIRMED: ['已确认', 'confirmed'],
  COMPLETED: ['已完成', 'completed'],
  CANCELLED: ['已取消', 'cancelled']
}

const todayNumber = computed(() => stats.value?.todayAppointments || 0)
const completionRate = computed(() => `${(stats.value?.completionRate || 0).toFixed(1)}%`)

onMounted(async () => {
  try {
    const [statsResult, appointmentsResult] = await Promise.all([
      api.get('/admin/stats'),
      api.get('/admin/appointments')
    ])
    stats.value = statsResult.data.data
    allAppointments.value = (appointmentsResult.data.data || []).map(normalizeAppointment)
    recentAppointments.value = allAppointments.value.slice(0, 3)
    await nextTick()
    render()
    window.addEventListener('resize', resizeCharts)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '经营数据加载失败')
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  charts.forEach((chart) => chart.dispose())
})

function normalizeAppointment(item) {
  const date = new Date(item.scheduledAt)
  const pad = (value) => String(value).padStart(2, '0')
  return {
    ...item,
    time: `${pad(date.getHours())}:${pad(date.getMinutes())}`,
    status: statusMap[item.status] || ['待确认', 'pending']
  }
}

function resizeCharts() {
  charts.forEach((chart) => chart.resize())
}

function trendValues(key) {
  return (stats.value?.[key] || []).map((item) => Number(item.value) || 0)
}

function trendLabels(key) {
  return (stats.value?.[key] || []).map((item) => item.label)
}

function exportReport() {
  const statusLabel = (status) => Array.isArray(status) ? status[0] : statusMap[status]?.[0] || status
  const rows = [
    ['预约编号', '客户', '宠物', '服务', '门店', '预约时间', '状态', '金额'],
    ...allAppointments.value.map((item) => [
      item.id, item.userName, item.petName, item.serviceName, item.storeName,
      new Date(item.scheduledAt).toLocaleString('zh-CN'), statusLabel(item.status), item.price
    ])
  ]
  const csv = rows.map((row) => row.map((cell) => `"${String(cell ?? '').replaceAll('"', '""')}"`).join(',')).join('\r\n')
  const url = URL.createObjectURL(new Blob([`\ufeff${csv}`], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = `毛球管家预约报表-${new Date().toISOString().slice(0, 10)}.csv`
  link.click()
  URL.revokeObjectURL(url)
  ElMessage.success('预约报表已导出')
}

function render() {
  charts.forEach((chart) => chart.dispose())
  const text = '#6f7f78'
  const grid = { left: 8, right: 12, top: 12, bottom: 8, containLabel: true }
  const revenue = init(revenueChart.value)
  revenue.setOption({
    tooltip: { trigger: 'axis' },
    grid,
    xAxis: { type: 'category', data: trendLabels('revenueTrend'), axisLine: { lineStyle: { color: '#dfe6e1' } }, axisLabel: { color: text } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#edf1ee' } }, axisLabel: { color: text } },
    series: [{ data: trendValues('revenueTrend'), type: 'line', smooth: true, symbol: 'circle', symbolSize: 7, lineStyle: { color: '#1f715b', width: 3 }, itemStyle: { color: '#1f715b', borderColor: '#fff', borderWidth: 2 }, areaStyle: { color: 'rgba(31,113,91,.14)' } }]
  })
  const bookings = init(bookingChart.value)
  bookings.setOption({
    tooltip: { trigger: 'axis' },
    grid,
    xAxis: { type: 'category', data: trendLabels('bookingsTrend'), axisLabel: { color: text }, axisLine: { lineStyle: { color: '#dfe6e1' } } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#edf1ee' } }, axisLabel: { color: text } },
    series: [{ data: trendValues('bookingsTrend'), type: 'bar', barWidth: 18, itemStyle: { color: '#f3b63f', borderRadius: [4, 4, 0, 0] } }]
  })
  const pie = init(pieChart.value)
  pie.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, icon: 'circle', textStyle: { color: text } },
    series: [{
      type: 'pie',
      radius: ['48%', '72%'],
      center: ['50%', '42%'],
      label: { show: false },
      data: (stats.value?.distribution || []).map((item, index) => ({
        name: item.name,
        value: item.value,
        itemStyle: { color: ['#1f715b', '#f3b63f', '#ef6f61', '#73a6b3'][index % 4] }
      }))
    }]
  })
  charts = [revenue, bookings, pie]
}
</script>

<template>
  <div class="dashboard-page">
    <div class="dashboard-topline">
      <div>
        <p class="page-kicker">STORE OPERATIONS</p>
        <h2>今天，生意怎么样？</h2>
      </div>
      <el-button class="export-button" @click="exportReport"><Download /> 导出报表</el-button>
    </div>

    <div class="admin-stats">
      <div class="admin-stat-card">
        <div class="admin-stat-icon green"><Money /></div>
        <span>本月营业额</span>
        <strong>¥{{ stats?.monthRevenue || 0 }}</strong>
        <small><ArrowUp /> 数据库实时统计</small>
      </div>
      <div class="admin-stat-card">
        <div class="admin-stat-icon orange"><Calendar /></div>
        <span>总预约数</span>
        <strong>{{ stats?.totalAppointments || 0 }}</strong>
        <small><ArrowUp /> 今日 {{ todayNumber }} 笔</small>
      </div>
      <div class="admin-stat-card">
        <div class="admin-stat-icon blue"><CircleCheck /></div>
        <span>完成率</span>
        <strong>{{ completionRate }}</strong>
        <small>已完成预约占比</small>
      </div>
      <div class="admin-stat-card">
        <div class="admin-stat-icon pink"><User /></div>
        <span>活跃客户</span>
        <strong>{{ stats?.activeCustomers || 0 }}</strong>
        <small>客户总数 {{ stats?.totalUsers || 0 }}</small>
      </div>
    </div>

    <div class="chart-grid">
      <section class="chart-card">
        <div class="chart-heading">
          <div><span>营业趋势</span><strong>¥{{ stats?.monthRevenue || 0 }} <small>本月累计</small></strong></div>
          <el-select model-value="近 7 天" size="small"><el-option label="近 7 天" value="近 7 天" /></el-select>
        </div>
        <div ref="revenueChart" class="chart"></div>
      </section>
      <section class="chart-card">
        <div class="chart-heading">
          <div><span>预约趋势</span><strong>{{ todayNumber }} <small>今日预约</small></strong></div>
          <el-select model-value="近 7 天" size="small"><el-option label="近 7 天" value="近 7 天" /></el-select>
        </div>
        <div ref="bookingChart" class="chart"></div>
      </section>
      <section class="chart-card pie-card">
        <div class="chart-heading">
          <div><span>服务项目占比</span><strong>{{ stats?.distribution?.length || 0 }} <small>项服务</small></strong></div>
        </div>
        <div ref="pieChart" class="chart pie-chart"></div>
      </section>
    </div>

    <div class="dashboard-bottom">
      <section class="recent-panel">
        <div class="section-title">
          <div><div class="eyebrow">LIVE FEED</div><h2>最新预约</h2></div>
          <RouterLink to="/admin/appointments" class="text-link">查看全部 <span>›</span></RouterLink>
        </div>
        <div v-for="item in recentAppointments" :key="item.id" class="feed-row">
          <span class="feed-avatar">🐾</span>
          <div>
            <strong>{{ item.petName }} · {{ item.serviceName }}</strong>
            <small>{{ item.userName }} · {{ item.storeName }}</small>
          </div>
          <b>{{ item.time }}</b>
          <span :class="['status-pill', item.status[1]]">{{ item.status[0] }}</span>
        </div>
      </section>
      <section class="today-panel">
        <div class="eyebrow">TODAY AT A GLANCE</div>
        <div class="today-number">{{ todayNumber }} <small>笔预约</small></div>
        <div class="progress-line"><span :style="{ width: completionRate }"></span></div>
        <p>数据库中共有 <strong>{{ stats?.totalPets || 0 }}</strong> 份宠物档案</p>
        <div class="team-avatars"><span>林</span><span>许</span><span>王</span><span>+4</span></div>
        <small>经营数据已接入数据库</small>
      </section>
    </div>
  </div>
</template>
