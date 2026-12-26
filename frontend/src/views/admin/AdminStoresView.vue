<script setup>
import { computed, onMounted, ref } from 'vue'
import { Clock, Delete, Edit, Location, MoreFilled, Phone, Plus, User } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useStoresStore } from '../../stores/stores'

const storesStore = useStoresStore()
const stores = computed(() => storesStore.items)
const dialog = ref(false)
const saving = ref(false)
const draft = ref(createDraft())

onMounted(async () => {
  try { await storesStore.load(true) } catch { ElMessage.error(storesStore.error || '门店加载失败') }
})

function createDraft(store = {}) {
  return {
    id: store.id ?? null,
    name: store.name ?? '',
    address: store.address ?? '',
    phone: store.phone ?? '0571-8888-2098',
    distance: store.distance ?? '2.5 km',
    rating: store.rating ?? 4.9,
    businessHours: store.businessHours ?? '09:00-19:00',
    capacity: store.capacity ?? 3,
    managerName: store.managerName ?? '',
    description: store.description ?? '',
    active: store.active !== false
  }
}
function openCreate() { draft.value = createDraft(); dialog.value = true }
function openEdit(store) { draft.value = createDraft(store); dialog.value = true }

async function saveStore() {
  if (!draft.value.name.trim() || !draft.value.address.trim()) { ElMessage.warning('请填写门店名称和地址'); return }
  if (!/^([01]\d|2[0-3]):[0-5]\d-([01]\d|2[0-3]):[0-5]\d$/.test(draft.value.businessHours.trim())) {
    ElMessage.warning('营业时间格式需为 HH:mm-HH:mm')
    return
  }
  saving.value = true
  try {
    await storesStore.saveStore(draft.value)
    dialog.value = false
    ElMessage.success('门店配置已保存')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally { saving.value = false }
}

async function handleAction(command, store) {
  if (command === 'edit') { openEdit(store); return }
  if (command === 'toggle') {
    try {
      const updated = await storesStore.toggleStoreActive(store)
      ElMessage.success(`「${updated.name}」已设为${updated.active ? '营业中' : '暂停营业'}`)
    } catch (error) { ElMessage.error(error.response?.data?.message || '状态更新失败') }
    return
  }
  if (command === 'delete') {
    try {
      await ElMessageBox.confirm(`删除「${store.name}」？有预约记录的门店建议设为暂停营业。`, '删除门店', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
      await storesStore.removeStore(store.id)
      ElMessage.success('已删除门店')
    } catch (error) {
      if (error !== 'cancel' && error !== 'close') ElMessage.error(error.response?.data?.message || '删除失败')
    }
  }
}
</script>

<template>
  <div v-loading="storesStore.loading" class="list-page">
    <div class="toolbar-row">
      <h2>门店管理 <span>{{ stores.length }}</span></h2>
      <el-button class="primary-button small-button" @click="openCreate"><Plus /> 新增门店</el-button>
    </div>

    <div v-if="stores.length" class="store-admin-grid">
      <article v-for="store in stores" :key="store.id" class="store-admin-card" :class="{ 'is-inactive': !store.active }">
        <div class="service-admin-accent" :style="{ background: store.active ? '#1e5c4a' : '#7c8983' }"></div>
        <div class="service-admin-top">
          <div style="display: flex; gap: 6px; align-items: center;">
            <span :class="['status-pill', store.active ? 'confirmed' : 'completed']">{{ store.active ? '营业中' : '已停业' }}</span>
            <span class="cat-label">{{ store.slots }}</span>
          </div>
          <el-dropdown trigger="click" @command="(cmd) => handleAction(cmd, store)">
            <el-button text :icon="MoreFilled" aria-label="更多操作" />
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit"><Edit /> 编辑配置</el-dropdown-item>
                <el-dropdown-item command="toggle">{{ store.active ? '暂停营业' : '恢复营业' }}</el-dropdown-item>
                <el-dropdown-item command="delete" divided><span style="color: var(--danger);"><Delete style="width: 13px;" /> 删除</span></el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>

        <h3>{{ store.name }}</h3>
        <p>{{ store.description }}</p>

        <div style="display: grid; gap: 6px; margin-top: 14px; font-size: 13px; color: var(--ink-soft);">
          <span><Location style="width: 13px; vertical-align: -2px; color: var(--spruce);" /> {{ store.address }}</span>
          <span><Clock style="width: 13px; vertical-align: -2px; color: var(--spruce);" /> {{ store.businessHours }}</span>
          <span><User style="width: 13px; vertical-align: -2px; color: var(--spruce);" /> 店长：{{ store.managerName || '未设置' }}，并行 {{ store.capacity }} 席</span>
          <span><Phone style="width: 13px; vertical-align: -2px; color: var(--spruce);" /> {{ store.phone || '未配置' }}</span>
        </div>

        <div class="service-admin-bottom">
          <strong>{{ store.rating.toFixed(1) }}</strong>
          <small>今日 {{ store.todayBookings }} 单</small>
          <el-button text @click="openEdit(store)"><Edit /> 配置</el-button>
        </div>
      </article>
    </div>

    <el-empty v-else-if="!storesStore.loading" description="暂无门店" />

    <el-dialog v-model="dialog" :title="draft.id ? '编辑门店配置' : '新增门店'" width="560px">
      <el-form :model="draft" label-position="top">
        <div class="register-grid">
          <el-form-item label="门店名称" required><el-input v-model="draft.name" maxlength="120" /></el-form-item>
          <el-form-item label="值班店长"><el-input v-model="draft.managerName" maxlength="80" /></el-form-item>
        </div>
        <el-form-item label="地址" required><el-input v-model="draft.address" maxlength="255" /></el-form-item>
        <div class="register-grid">
          <el-form-item label="电话"><el-input v-model="draft.phone" maxlength="30" /></el-form-item>
          <el-form-item label="距离标签"><el-input v-model="draft.distance" maxlength="30" /></el-form-item>
        </div>
        <div class="register-grid">
          <el-form-item label="营业时间（HH:mm-HH:mm）"><el-input v-model="draft.businessHours" placeholder="09:00-19:00" /></el-form-item>
          <el-form-item label="并行洗护工位"><el-input-number v-model="draft.capacity" :min="1" :max="30" style="width: 100%" /></el-form-item>
        </div>
        <el-form-item label="门店介绍"><el-input v-model="draft.description" type="textarea" :rows="3" maxlength="500" show-word-limit /></el-form-item>
        <el-form-item label="营业状态"><el-switch v-model="draft.active" active-text="正常营业" inactive-text="暂停营业" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button class="primary-button small-button" :loading="saving" @click="saveStore">保存更改</el-button>
      </template>
    </el-dialog>
  </div>
</template>
