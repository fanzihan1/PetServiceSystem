<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, Edit, MoreFilled, Plus, Star } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePetsStore } from '../../stores/pets'

const petStore = usePetsStore()
const pets = computed(() => petStore.items)
const dialog = ref(false)
const petForm = ref(createDraft())

onMounted(async () => {
  try {
    await petStore.load()
  } catch {
    ElMessage.error(petStore.error)
  }
})

function createDraft(pet = {}) {
  return {
    id: pet.id ?? null,
    name: pet.name ?? '',
    type: pet.type ?? '狗狗',
    species: pet.species ?? pet.type ?? '狗狗',
    breed: pet.breed ?? '',
    age: pet.age ?? '',
    weight: pet.weight ?? '',
    note: pet.note ?? ''
  }
}

function openCreate() {
  petForm.value = createDraft()
  dialog.value = true
}

function openEdit(pet) {
  petForm.value = createDraft(pet)
  dialog.value = true
}

async function savePet() {
  if (!petForm.value.name.trim()) {
    ElMessage.warning('请填写宠物名字')
    return
  }
  try {
    await petStore.savePet(petForm.value)
    dialog.value = false
    ElMessage.success('宠物档案已保存到数据库')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '宠物档案保存失败')
  }
}

async function removePet(pet) {
  try {
    await ElMessageBox.confirm(`确定删除「${pet.name}」的档案吗？`, '删除档案', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await petStore.removePet(pet.id)
    ElMessage.success('宠物档案已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.response?.data?.message || '宠物档案删除失败')
    }
  }
}

function selectCommand(command, pet) {
  if (command === 'edit') openEdit(pet)
  if (command === 'delete') removePet(pet)
}
</script>

<template>
  <div class="list-page">
    <div class="toolbar-row">
      <div>
        <p class="page-kicker">THEY ARE FAMILY</p>
        <h2>我的毛孩子 <span>{{ pets.length }}</span></h2>
      </div>
    </div>

    <div class="pet-profile-grid">
      <article v-for="pet in pets" :key="pet.id" class="pet-profile">
        <div class="pet-profile-top">
          <div class="large-pet-avatar">{{ pet.avatar }}</div>
          <el-dropdown trigger="click" @command="(command) => selectCommand(command, pet)">
            <el-button text :icon="MoreFilled" aria-label="更多操作" />
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit"><Edit /> 编辑档案</el-dropdown-item>
                <el-dropdown-item command="delete"><Delete /> 删除档案</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        <h3>{{ pet.name }}</h3>
        <p>{{ pet.type }} · {{ pet.breed }}</p>
        <div class="pet-data">
          <span><small>年龄</small><b>{{ pet.age || '未填写' }}</b></span>
          <span><small>体重</small><b>{{ pet.weight || '未填写' }}</b></span>
        </div>
        <div class="pet-note"><Star /> {{ pet.note || '暂未添加护理备注' }}</div>
        <el-button text class="edit-button" @click="openEdit(pet)"><Edit /> 编辑档案</el-button>
      </article>
      <button class="add-pet-card" @click="openCreate">
        <span><Plus /></span>
        <strong>添加毛孩子</strong>
        <small>建立专属护理档案</small>
      </button>
    </div>

    <el-dialog v-model="dialog" :title="petForm.id ? '编辑毛孩子' : '添加毛孩子'">
      <el-form :model="petForm" label-position="top">
        <el-form-item label="名字"><el-input v-model="petForm.name" placeholder="例如：可乐" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="petForm.type" @change="petForm.species = petForm.type">
            <el-radio-button label="狗狗" />
            <el-radio-button label="猫咪" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="品种"><el-input v-model="petForm.breed" /></el-form-item>
        <el-form-item label="年龄"><el-input v-model="petForm.age" placeholder="例如：1 岁" /></el-form-item>
        <el-form-item label="体重"><el-input v-model="petForm.weight" placeholder="例如：5 kg" /></el-form-item>
        <el-form-item label="护理备注"><el-input v-model="petForm.note" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button class="primary-button" @click="savePet">保存档案</el-button>
      </template>
    </el-dialog>
  </div>
</template>
