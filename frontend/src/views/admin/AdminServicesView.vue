<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, Edit, MoreFilled, Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useServicesStore } from '../../stores/services'

const serviceStore = useServicesStore()
const services = computed(() => serviceStore.services)
const dialog = ref(false)
const saving = ref(false)
const selected = ref(createDraft())

const categoryPresets = ['日常护理', '美容造型', '猫咪护理', 'SPA奢护', '专项护理']
const colorSwatches = ['#1e5c4a', '#d99429', '#2a9d8f', '#c86f60', '#5c88b5', '#6d9886', '#8b7355']

onMounted(async () => {
  try { await serviceStore.load(true) } catch { ElMessage.error(serviceStore.error || '服务加载失败') }
})

function createDraft(service = {}) {
  return {
    id: service.id ?? null,
    name: service.name ?? '',
    category: service.category ?? '日常护理',
    price: service.price ?? 98,
    durationMinutes: service.durationMinutes ?? 60,
    description: service.description ?? '',
    color: service.color ?? '#1e5c4a',
    popular: Boolean(service.popular),
    active: service.active !== false
  }
}
function openCreate() { selected.value = createDraft(); dialog.value = true }
function openEdit(service) { selected.value = createDraft(service); dialog.value = true }

async function saveService() {
  if (!selected.value.name.trim()) { ElMessage.warning('请填写项目名称'); return }
  saving.value = true
  try {
    await serviceStore.saveService(selected.value)
    dialog.value = false
    ElMessage.success('护理项目已保存')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally { saving.value = false }
}

async function handleMore(command, service) {
  if (command === 'edit') { openEdit(service); return }
  if (command === 'toggle') {
    try {
      const updated = await serviceStore.toggleServiceActive(service)
      ElMessage.success(`「${updated.name}」已${updated.active ? '上架' : '停用'}`)
    } catch (error) { ElMessage.error(error.response?.data?.message || '操作失败') }
    return
  }
  if (command === 'delete') {
    try {
      await ElMessageBox.confirm(`删除「${service.name}」？若已被历史订单引用建议改为停用。`, '删除项目', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
      await serviceStore.removeService(service.id)
      ElMessage.success('已删除项目')
    } catch (error) {
      if (error !== 'cancel' && error !== 'close') ElMessage.error(error.response?.data?.message || '删除失败')
    }
  }
}
</script>

<template>
  <div v-loading="serviceStore.loading" class="list-page">
    <div class="toolbar-row">
      <h2>护理菜单 <span>{{ services.length }}</span></h2>
      <el-button class="primary-button small-button" @click="openCreate"><Plus /> 新增项目</el-button>
    </div>

    <div v-if="services.length" class="service-admin-grid">
      <article v-for="service in services" :key="service.id" class="service-admin-card" :class="{ 'is-inactive': !service.active }">
        <div class="service-admin-accent" :style="{ background: service.color }"></div>
        <div class="service-admin-top">
          <div style="display: flex; align-items: center; gap: 6px; flex-wrap: wrap;">
            <span class="cat-label">{{ service.category }}</span>
            <span :class="['status-pill', service.active ? 'confirmed' : 'completed']">{{ service.active ? '已上架' : '已停用' }}</span>
            <span v-if="service.popular" class="hot-badge">热门</span>
          </div>
          <el-dropdown trigger="click" @command="(command) => handleMore(command, service)">
            <el-button text :icon="MoreFilled" aria-label="更多操作" />
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit"><Edit /> 编辑</el-dropdown-item>
                <el-dropdown-item command="toggle">{{ service.active ? '停用下架' : '重新上架' }}</el-dropdown-item>
                <el-dropdown-item command="delete" divided><span style="color: var(--danger);"><Delete style="width: 13px;" /> 删除</span></el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        <h3>{{ service.name }}</h3>
        <p>{{ service.description || '暂无说明' }}</p>
        <div class="service-admin-bottom">
          <strong>¥{{ service.price }}</strong>
          <small>约 {{ service.durationMinutes }} 分钟</small>
          <el-button text @click="openEdit(service)"><Edit /> 编辑</el-button>
        </div>
      </article>
    </div>

    <el-empty v-else-if="!serviceStore.loading" description="暂无护理项目" />

    <el-dialog v-model="dialog" :title="selected.id ? '编辑护理项目' : '新增护理项目'" width="540px">
      <el-form :model="selected" label-position="top">
        <div class="register-grid">
          <el-form-item label="项目名称" required><el-input v-model="selected.name" maxlength="120" /></el-form-item>
          <el-form-item label="分类">
            <el-select v-model="selected.category" filterable allow-create default-first-option>
              <el-option v-for="c in categoryPresets" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
        </div>
        <div class="register-grid">
          <el-form-item label="定价（元）"><el-input-number v-model="selected.price" :min="0" :max="9999" :precision="2" style="width: 100%" /></el-form-item>
          <el-form-item label="时长（分钟）"><el-input-number v-model="selected.durationMinutes" :min="15" :max="360" :step="15" style="width: 100%" /></el-form-item>
        </div>
        <el-form-item label="识别色">
          <div class="color-swatches">
            <button v-for="c in colorSwatches" :key="c" type="button" class="color-swatch" :class="{ selected: selected.color === c }" :style="{ background: c }" @click="selected.color = c" />
          </div>
        </el-form-item>
        <el-form-item label="服务说明"><el-input v-model="selected.description" type="textarea" :rows="3" maxlength="500" show-word-limit /></el-form-item>
        <div class="register-grid">
          <el-form-item label="设为热门"><el-switch v-model="selected.popular" /></el-form-item>
          <el-form-item label="上架接单"><el-switch v-model="selected.active" /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button class="primary-button small-button" :loading="saving" @click="saveService">保存更改</el-button>
      </template>
    </el-dialog>
  </div>
</template>
