<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Calendar, Delete, Edit, MoreFilled, Plus, Star } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePetsStore } from '../../stores/pets'

const router = useRouter()
const petStore = usePetsStore()
const pets = computed(() => petStore.items)
const dialog = ref(false)
const saving = ref(false)
const petForm = ref(createDraft())

const speciesOptions = ['狗狗', '猫咪', '兔兔', '仓鼠/小宠', '其他']
const genderOptions = ['弟弟', '妹妹', '未知']

function isCat(species = '') {
  return species.includes('猫') || species.toLowerCase().includes('cat')
}

onMounted(async () => {
  try {
    await petStore.load()
  } catch {
    ElMessage.error(petStore.error || '宠物档案加载失败')
  }
})

function createDraft(pet = {}) {
  return {
    id: pet.id ?? null,
    name: pet.name ?? '',
    species: pet.species ?? pet.type ?? '狗狗',
    breed: pet.breed ?? '',
    ageYears: pet.ageYears ?? 1,
    ageMonths: pet.ageMonths ?? 0,
    weight: pet.weight ?? '',
    gender: pet.gender ?? '弟弟',
    sterilized: Boolean(pet.sterilized),
    note: pet.note ?? ''
  }
}

function openCreate() { petForm.value = createDraft(); dialog.value = true }
function openEdit(pet) { petForm.value = createDraft(pet); dialog.value = true }
function bookForPet(pet) { router.push({ path: '/app/appointments', query: { book: '1', petId: pet.id } }) }

async function savePet() {
  if (!petForm.value.name.trim()) {
    ElMessage.warning('请填写宠物名字')
    return
  }
  saving.value = true
  try {
    await petStore.savePet(petForm.value)
    dialog.value = false
    ElMessage.success('档案已保存')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败，请重试')
  } finally {
    saving.value = false
  }
}

async function removePet(pet) {
  try {
    await ElMessageBox.confirm(`删除「${pet.name}」的档案？如已有预约记录将自动保留不可删除。`, '删除档案', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await petStore.removePet(pet.id)
    ElMessage.success('档案已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.response?.data?.message || '删除失败')
    }
  }
}

function selectCommand(command, pet) {
  if (command === 'edit') openEdit(pet)
  if (command === 'delete') removePet(pet)
}
</script>

<template>
  <div v-loading="petStore.loading" class="list-page">
    <div class="toolbar-row">
      <h2>毛孩子档案 <span>{{ pets.length }}</span></h2>
      <el-button class="primary-button small-button" @click="openCreate">
        <Plus /> 添加毛孩子
      </el-button>
    </div>

    <div class="pet-profile-grid">
      <article v-for="pet in pets" :key="pet.id" class="pet-profile">
        <div class="pet-profile-top">
          <div class="large-pet-avatar" :class="{ 'is-cat': isCat(pet.species) }">
            {{ (pet.name || '宠').slice(0, 1) }}
          </div>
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
        <p>{{ [pet.species, pet.breed].filter(Boolean).join(' / ') }}</p>

        <div class="pet-tags">
          <span v-if="pet.gender" class="pet-tag">{{ pet.gender }}</span>
          <span class="pet-tag">{{ pet.sterilized ? '已绝育' : '未绝育' }}</span>
        </div>

        <div class="pet-data">
          <span>
            <small>年龄</small>
            <b>{{ pet.age || '未填写' }}</b>
          </span>
          <span>
            <small>体重</small>
            <b>{{ pet.weight || '未填写' }}</b>
          </span>
        </div>

        <div class="pet-note">
          <Star />
          <span>{{ pet.note || '未填写洗护习惯或敏感注意事项' }}</span>
        </div>

        <div class="pet-card-footer">
          <el-button text @click="openEdit(pet)"><Edit /> 编辑</el-button>
          <el-button class="secondary-button small-button" @click="bookForPet(pet)">
            <Calendar /> 预约洗护
          </el-button>
        </div>
      </article>

      <button type="button" class="add-pet-card" @click="openCreate">
        <span><Plus /></span>
        <strong>添加毛孩子</strong>
        <small>记录品种、性格与洗护偏好</small>
      </button>
    </div>

    <el-dialog v-model="dialog" :title="petForm.id ? '编辑宠物档案' : '添加宠物档案'" width="540px">
      <el-form :model="petForm" label-position="top">
        <div class="register-grid">
          <el-form-item label="昵称" required>
            <el-input v-model="petForm.name" maxlength="80" placeholder="例如：豆豆" />
          </el-form-item>
          <el-form-item label="品种">
            <el-input v-model="petForm.breed" maxlength="80" placeholder="例如：比熊、英短" />
          </el-form-item>
        </div>

        <el-form-item label="类型">
          <el-radio-group v-model="petForm.species">
            <el-radio-button v-for="sp in speciesOptions" :key="sp" :value="sp">
              {{ sp }}
            </el-radio-button>
          </el-radio-group>
        </el-form-item>

        <div class="register-grid">
          <el-form-item label="年龄（周岁）">
            <el-input-number v-model="petForm.ageYears" :min="0" :max="50" style="width: 100%" />
          </el-form-item>
          <el-form-item label="月龄（0-11 个月）">
            <el-input-number v-model="petForm.ageMonths" :min="0" :max="11" style="width: 100%" />
          </el-form-item>
        </div>

        <div class="register-grid">
          <el-form-item label="体重">
            <el-input v-model="petForm.weight" maxlength="30" placeholder="例如：6.8 kg" />
          </el-form-item>
          <el-form-item label="性别与绝育">
            <div style="display: flex; align-items: center; gap: 12px; width: 100%;">
              <el-select v-model="petForm.gender" style="flex: 1">
                <el-option v-for="g in genderOptions" :key="g" :label="g" :value="g" />
              </el-select>
              <el-checkbox v-model="petForm.sterilized">已绝育</el-checkbox>
            </div>
          </el-form-item>
        </div>

        <el-form-item label="护理注意事项（美容师与 AI 管家参考）">
          <el-input
            v-model="petForm.note"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="例如：怕吹风机高档、耳道敏感、喜欢冻干奖励"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button class="primary-button small-button" :loading="saving" @click="savePet">保存档案</el-button>
      </template>
    </el-dialog>
  </div>
</template>
