<script setup>
import { computed, onMounted, ref } from 'vue'
import { Search, Filter, MoreFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAppointmentsStore } from '../../stores/appointments'

const store = useAppointmentsStore()
const search = ref('')
const statusFilter = ref('all')

onMounted(async () => {
  try {
    await store.loadAll()
  } catch {
    ElMessage.error(store.error)
  }
})

const statusMap = {
  confirmed: ['已确认', 'confirmed'],
  pending: ['待确认', 'pending'],
  completed: ['已完成', 'completed'],
  cancelled: ['已取消', 'cancelled']
}

const filteredItems = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  return store.items.filter((item) => {
    const matchesKeyword =
      !keyword ||
      [item.id, item.pet, item.type, item.store, item.date, item.time, item.status]
        .join(' ')
        .toLowerCase()
        .includes(keyword)
    const matchesStatus = statusFilter.value === 'all' || item.status === statusFilter.value
    return matchesKeyword && matchesStatus
  })
})

function setFilter(status) {
  statusFilter.value = status
}

async function handleMore(command, item) {
  if (command === 'copy-id') {
    try {
      await navigator.clipboard.writeText(item.id)
      ElMessage.success('预约号已复制')
    } catch {
      ElMessage.info(item.id)
    }
    return
  }

  try {
    await store.updateStatus(item.id, command)
    ElMessage.success(`已更新为${statusMap[command][0]}`)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '预约状态更新失败')
  }
}
</script>

<template>
  <div class="list-page">
    <div class="toolbar-row">
      <div>
        <p class="page-kicker">STORE OPERATIONS</p>
        <h2>预约管理 <span>{{ filteredItems.length }}</span></h2>
      </div>
      <div class="toolbar-actions">
        <el-input v-model="search" placeholder="搜索客户或宠物" :prefix-icon="Search" />
        <el-popover placement="bottom-end" trigger="click" :width="260">
          <div class="filter-popover">
            <div class="filter-title">预约状态</div>
            <el-radio-group v-model="statusFilter" aria-label="预约状态">
              <el-radio label="all">全部</el-radio>
              <el-radio label="pending">待确认</el-radio>
              <el-radio label="confirmed">已确认</el-radio>
              <el-radio label="completed">已完成</el-radio>
              <el-radio label="cancelled">已取消</el-radio>
            </el-radio-group>
            <div class="filter-actions">
              <el-button text @click="setFilter('all')">清空筛选</el-button>
            </div>
          </div>
          <template #reference>
            <el-button :icon="Filter">筛选</el-button>
          </template>
        </el-popover>
      </div>
    </div>

    <div class="admin-table">
      <div class="table-head">
        <span>预约信息</span>
        <span>客户 / 宠物</span>
        <span>时间与门店</span>
        <span>金额</span>
        <span>状态</span>
        <span></span>
      </div>

      <div v-for="item in filteredItems" :key="item.id" class="table-row">
        <div>
          <strong>{{ item.type }}</strong>
          <small>{{ item.id }}</small>
        </div>
        <div>
          <strong>{{ item.pet }}</strong>
          <small>{{ item.userName }}</small>
        </div>
        <div>
          <strong>{{ item.date }} {{ item.time }}</strong>
          <small>{{ item.store }}</small>
        </div>
        <b>¥{{ item.price }}</b>
        <span :class="['status-pill', statusMap[item.status][1]]">{{ statusMap[item.status][0] }}</span>
        <el-dropdown trigger="click" @command="(command) => handleMore(command, item)">
          <el-button text :icon="MoreFilled" aria-label="更多操作" />
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="confirmed" :disabled="item.status === 'confirmed'">
                标记已确认
              </el-dropdown-item>
              <el-dropdown-item command="completed" :disabled="item.status === 'completed'">
                标记已完成
              </el-dropdown-item>
              <el-dropdown-item command="cancelled" :disabled="item.status === 'cancelled'">
                标记已取消
              </el-dropdown-item>
              <el-dropdown-item command="copy-id">复制预约号</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
  </div>
</template>
