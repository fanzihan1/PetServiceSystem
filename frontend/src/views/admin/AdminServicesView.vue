<script setup>
import { computed, onMounted, ref } from 'vue'
import { Edit, Plus, MoreFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useServicesStore } from '../../stores/services'

const serviceStore = useServicesStore()
const services = computed(() => serviceStore.services)
const dialog = ref(false)
const selected = ref(createDraft())

onMounted(async () => {
  try {
    await serviceStore.load(true)
  } catch {
    ElMessage.error(serviceStore.error)
  }
})

function createDraft(service = {}) {
  return {
    id: service.id ?? null,
    name: service.name ?? '',
    category: service.category ?? '日常护理',
    price: service.price ?? 0,
    duration: service.duration ?? '60 分钟',
    description: service.description ?? '',
    color: service.color ?? '#8bbf9f',
    popular: service.popular ?? false,
    active: service.active !== false
  }
}

function openCreate() {
  selected.value = createDraft()
  dialog.value = true
}

function openEdit(service) {
  selected.value = createDraft(service)
  dialog.value = true
}

async function saveService() {
  if (!selected.value.name.trim()) {
    ElMessage.warning('请先填写项目名称')
    return
  }
  try {
    await serviceStore.saveService(selected.value)
    dialog.value = false
    ElMessage.success('服务项目已保存并同步服务器')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '服务项目保存失败')
  }
}

async function handleMore(command, service) {
  if (command === 'edit') {
    openEdit(service)
    return
  }
  if (command === 'toggle') {
    try {
      const updated = await serviceStore.toggleServiceActive(service)
      ElMessage.success(`服务项目已${updated.active === false ? '停用' : '上架'}并同步服务器`)
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '服务状态更新失败')
    }
  }
}
</script>

<template>
  <div class="list-page">
    <div class="toolbar-row">
      <div>
        <p class="page-kicker">SERVICE CATALOG</p>
        <h2>服务项目 <span>{{ services.length }}</span></h2>
      </div>
      <el-button class="primary-button" @click="openCreate">
        <Plus /> 新增服务
      </el-button>
    </div>

    <div class="service-admin-grid">
      <article v-for="service in services" :key="service.id" class="service-admin-card">
        <div class="service-admin-accent" :style="{ background: service.color }"></div>
        <div class="service-admin-top">
          <span>{{ service.category }}</span>
          <el-dropdown trigger="click" @command="(command) => handleMore(command, service)">
            <el-button text :icon="MoreFilled" aria-label="更多操作" />
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit">
                  <Edit /> 编辑
                </el-dropdown-item>
                <el-dropdown-item command="toggle">
                  {{ service.active === false ? '上架服务' : '停用服务' }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        <h3>{{ service.name }}</h3>
        <p>{{ service.description }}</p>
        <div class="service-admin-bottom">
          <strong>¥{{ service.price }}</strong>
          <small>{{ service.duration }}</small>
          <el-button text @click="openEdit(service)">
            <Edit /> 编辑
          </el-button>
        </div>
      </article>
    </div>

    <el-dialog v-model="dialog" title="服务项目" width="520px">
      <el-form :model="selected" label-position="top">
        <el-form-item label="项目名称">
          <el-input v-model="selected.name" />
        </el-form-item>
        <el-form-item label="服务分类">
          <el-input v-model="selected.category" />
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="selected.price" :min="0" :precision="0" />
        </el-form-item>
        <el-form-item label="时长">
          <el-input v-model="selected.duration" />
        </el-form-item>
        <el-form-item label="服务描述">
          <el-input v-model="selected.description" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="上架状态">
          <el-switch v-model="selected.active" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button class="primary-button" @click="saveService">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
