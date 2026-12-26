<script setup>
import { computed, onMounted, ref } from 'vue'
import { Check, EditPen, MoreFilled, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAppointmentsStore, APPOINTMENT_STATUS_META } from '../../stores/appointments'
import { useStoresStore } from '../../stores/stores'

const store = useAppointmentsStore()
const storesStore = useStoresStore()
const search = ref('')
const statusFilter = ref('all')
const storeFilter = ref('all')

const drawerOpen = ref(false)
const activeItem = ref(null)
const groomerNoteDraft = ref('')
const savingNote = ref(false)

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待确认' },
  { key: 'confirmed', label: '已确认' },
  { key: 'completed', label: '已完成' },
  { key: 'noshow', label: '未到店' },
  { key: 'cancelled', label: '已取消' }
]

onMounted(async () => {
  try {
    await Promise.all([store.loadAll(), storesStore.load(true)])
  } catch {
    ElMessage.error(store.error || '排班数据加载失败')
  }
})

function statusMeta(status) { return APPOINTMENT_STATUS_META[status] || APPOINTMENT_STATUS_META.pending }
function countForStatus(key) { return key === 'all' ? store.items.length : store.items.filter((i) => i.status === key).length }

const filteredItems = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  return store.items.filter((item) => {
    const matchesKeyword = !keyword || [item.id, item.userName, item.userPhone, item.pet, item.petBreed, item.type, item.store, item.date, item.time, item.notes].filter(Boolean).join(' ').toLowerCase().includes(keyword)
    const matchesStatus = statusFilter.value === 'all' || item.status === statusFilter.value
    const matchesStore = storeFilter.value === 'all' || item.store === storeFilter.value
    return matchesKeyword && matchesStatus && matchesStore
  })
})

function openDrawer(item) {
  activeItem.value = item
  groomerNoteDraft.value = item.groomerNote || ''
  drawerOpen.value = true
}

async function saveCareReport(targetStatus = null) {
  if (!activeItem.value) return
  savingNote.value = true
  try {
    const updated = await store.updateStatus(activeItem.value.id, targetStatus || activeItem.value.status, { groomerNote: groomerNoteDraft.value })
    activeItem.value = updated
    ElMessage.success(targetStatus === 'completed' ? '已完单并保存护理小结' : '护理小结已保存')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally { savingNote.value = false }
}

async function handleStatusAction(command, item) {
  if (command === 'detail') { openDrawer(item); return }
  if (command === 'copy-id') {
    try { await navigator.clipboard.writeText(String(item.id)); ElMessage.success(`已复制单号 #${item.id}`) } catch { ElMessage.info(`#${item.id}`) }
    return
  }
  if (command === 'cancelled') {
    try {
      const { value } = await ElMessageBox.prompt(`将「${item.userName} / ${item.pet}」预约标记为取消？`, '取消预约', {
        inputValue: item.cancellationReason || '门店排班协调取消',
        confirmButtonText: '确认取消',
        cancelButtonText: '返回',
        type: 'warning'
      })
      const updated = await store.updateStatus(item.id, 'cancelled', { cancellationReason: value || '门店排班协调取消' })
      if (activeItem.value?.id === updated.id) activeItem.value = updated
      ElMessage.success('已取消预约')
    } catch { /* dismissed */ }
    return
  }
  if (command === 'noshow') {
    try {
      await ElMessageBox.confirm(`将「${item.userName} / ${item.pet}」标记为未到店？`, '标记未到店', { type: 'warning', confirmButtonText: '确认', cancelButtonText: '返回' })
    } catch { return }
  }
  try {
    const updated = await store.updateStatus(item.id, command)
    if (activeItem.value?.id === updated.id) activeItem.value = updated
    ElMessage.success(`已更新为「${statusMeta(command).label}」`)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '更新失败')
  }
}
</script>

<template>
  <div v-loading="store.loading" class="list-page">
    <div class="toolbar-row">
      <h2>预约排班 <span>{{ filteredItems.length }}</span></h2>
      <div class="toolbar-actions">
        <el-select v-model="storeFilter" style="width: 150px;">
          <el-option label="全部门店" value="all" />
          <el-option v-for="s in storesStore.items" :key="s.id" :label="s.name" :value="s.name" />
        </el-select>
        <el-input v-model="search" placeholder="搜索姓名、手机、宠物或单号" :prefix-icon="Search" clearable style="width: 250px;" />
      </div>
    </div>

    <div class="status-tabs">
      <button v-for="tab in tabs" :key="tab.key" type="button" class="status-tab" :class="{ active: statusFilter === tab.key }" @click="statusFilter = tab.key">
        {{ tab.label }} <small>{{ countForStatus(tab.key) }}</small>
      </button>
    </div>

    <div v-if="filteredItems.length" class="admin-table">
      <div class="table-head">
        <span>项目 / 单号</span>
        <span>家长与宠物</span>
        <span>时间与门店</span>
        <span>金额</span>
        <span>状态</span>
        <span>操作</span>
      </div>

      <div v-for="item in filteredItems" :key="item.id" class="table-row table-row-clickable" @click="openDrawer(item)">
        <div>
          <strong>{{ item.type }}</strong>
          <small>
            #{{ item.id }}
            <template v-if="item.notes">，含备注</template>
            <template v-if="item.rating">，{{ item.rating }} 星</template>
          </small>
        </div>
        <div>
          <strong>{{ item.pet }} <span v-if="item.petBreed" style="font-weight: 400; color: var(--muted);">（{{ item.petBreed }}）</span></strong>
          <small>{{ item.userName }} {{ item.userPhone || '' }}</small>
        </div>
        <div>
          <strong>{{ item.date }} {{ item.time }}</strong>
          <small>{{ item.store }}，约 {{ item.durationMinutes }} 分钟</small>
        </div>
        <b class="tabular">¥{{ item.price }}</b>
        <div><span :class="['status-pill', statusMeta(item.status).pillClass]">{{ statusMeta(item.status).label }}</span></div>
        <div style="display: flex; align-items: center; gap: 4px;" @click.stop>
          <el-button v-if="item.status === 'pending'" size="small" type="primary" plain @click="handleStatusAction('confirmed', item)">确认</el-button>
          <el-dropdown trigger="click" @command="(cmd) => handleStatusAction(cmd, item)">
            <el-button text :icon="MoreFilled" aria-label="更多操作" />
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="detail"><EditPen /> 详情与小结</el-dropdown-item>
                <el-dropdown-item command="confirmed" :disabled="item.status === 'confirmed'">标记已确认</el-dropdown-item>
                <el-dropdown-item command="completed" :disabled="item.status === 'completed'">标记已完成</el-dropdown-item>
                <el-dropdown-item command="noshow" :disabled="item.status === 'noshow'">标记未到店</el-dropdown-item>
                <el-dropdown-item command="cancelled" :disabled="item.status === 'cancelled'" divided><span style="color: var(--danger);">取消预约</span></el-dropdown-item>
                <el-dropdown-item command="copy-id">复制单号</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </div>

    <el-empty v-else-if="!store.loading" description="没有符合筛选条件的预约" />

    <el-drawer v-model="drawerOpen" title="预约详情与护理小结" size="460px">
      <div v-if="activeItem" style="display: grid; gap: 18px;">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="单号">#{{ activeItem.id }}</el-descriptions-item>
          <el-descriptions-item label="状态"><span :class="['status-pill', statusMeta(activeItem.status).pillClass]">{{ statusMeta(activeItem.status).label }}</span></el-descriptions-item>
          <el-descriptions-item label="家长">{{ activeItem.userName }} {{ activeItem.userPhone ? `（${activeItem.userPhone}）` : '' }}</el-descriptions-item>
          <el-descriptions-item label="宠物">{{ activeItem.pet }} {{ [activeItem.petSpecies, activeItem.petBreed].filter(Boolean).join(' / ') }}</el-descriptions-item>
          <el-descriptions-item label="项目">{{ activeItem.type }}，¥{{ activeItem.price }}（约 {{ activeItem.durationMinutes }} 分钟）</el-descriptions-item>
          <el-descriptions-item label="时间门店">{{ activeItem.date }} {{ activeItem.time }}，{{ activeItem.store }}</el-descriptions-item>
          <el-descriptions-item label="家长备注">{{ activeItem.notes || '未填写' }}</el-descriptions-item>
          <el-descriptions-item v-if="activeItem.cancellationReason" label="取消说明"><span style="color: var(--danger);">{{ activeItem.cancellationReason }}</span></el-descriptions-item>
          <el-descriptions-item v-if="activeItem.rating" label="客户评价">
            <div style="color: var(--marigold-ink);">{{ '★'.repeat(activeItem.rating) }}（{{ activeItem.rating }} 分）</div>
            <div style="margin-top: 4px;">{{ activeItem.reviewComment }}</div>
          </el-descriptions-item>
        </el-descriptions>

        <div class="care-report-box" style="margin-top: 0;">
          <strong>美容师护理小结（同步给家长和 AI 管家）</strong>
          <el-input v-model="groomerNoteDraft" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="记录皮毛状态、耳道/指甲情况及下次复洗建议" style="margin-top: 8px;" />
          <div style="display: flex; gap: 10px; justify-content: flex-end; margin-top: 12px;">
            <el-button class="secondary-button small-button" :loading="savingNote" @click="saveCareReport()">保存小结</el-button>
            <el-button v-if="activeItem.status !== 'completed'" class="primary-button small-button" :loading="savingNote" @click="saveCareReport('completed')"><Check /> 保存并完单</el-button>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>
