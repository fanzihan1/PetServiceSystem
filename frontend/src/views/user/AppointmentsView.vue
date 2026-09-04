<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { Clock, Location, MoreFilled, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { useAppointmentsStore } from '../../stores/appointments'
import { usePetsStore } from '../../stores/pets'
import { useServicesStore } from '../../stores/services'
import { useStoresStore } from '../../stores/stores'

const appointmentStore = useAppointmentsStore()
const petsStore = usePetsStore()
const serviceStore = useServicesStore()
const storesStore = useStoresStore()
const route = useRoute()
const router = useRouter()
function tomorrow() {
  const date = new Date()
  date.setDate(date.getDate() + 1)
  const offset = date.getTimezoneOffset() * 60 * 1000
  return new Date(date.getTime() - offset).toISOString().slice(0, 10)
}
const dialog = ref(false)
const form = ref({
  petId: null,
  serviceId: null,
  storeName: '',
  date: tomorrow(),
  time: '10:00',
  notes: ''
})

const pets = computed(() => petsStore.items)
const services = computed(() => serviceStore.activeServices)
const stores = computed(() => storesStore.items)
const statusMap = {
  confirmed: ['已确认', 'confirmed'],
  pending: ['待确认', 'pending'],
  completed: ['已完成', 'completed'],
  cancelled: ['已取消', 'cancelled']
}
const cancellationOptions = ['临时有事', '时间安排有变化', '宠物当前不适合护理', '其他']
const detailDialog = ref(false)
const selectedAppointment = ref(null)
const cancelDialog = ref(false)
const cancelTarget = ref(null)
const cancelOption = ref(cancellationOptions[0])
const cancelDetail = ref('')

onMounted(async () => {
  try {
    await Promise.all([
      appointmentStore.loadMine(),
      petsStore.load(),
      serviceStore.load(),
      storesStore.load()
    ])
    setDefaults()
    if (route.query.serviceId || route.query.store || route.query.book) openBooking()
  } catch {
    ElMessage.error('预约页面数据加载失败')
  }
})

watch([pets, services, stores], setDefaults, { immediate: true })

function setDefaults() {
  if (!form.value.petId && pets.value.length) form.value.petId = pets.value[0].id
  if (!form.value.serviceId && services.value.length) form.value.serviceId = services.value[0].id
  if (!form.value.storeName && stores.value.length) form.value.storeName = stores.value[0].name
  if (route.query.serviceId && services.value.some((item) => item.id === Number(route.query.serviceId))) {
    form.value.serviceId = Number(route.query.serviceId)
  }
  if (route.query.store && stores.value.some((item) => item.name === route.query.store)) {
    form.value.storeName = route.query.store
  }
}

function openBooking() {
  setDefaults()
  if (!pets.value.length) {
    ElMessage.info('请先添加一只毛孩子，再开始预约')
    router.push('/app/pets')
    return
  }
  dialog.value = true
}

async function submit() {
  if (!form.value.petId || !form.value.serviceId || !form.value.storeName) {
    ElMessage.warning('请先选择宠物、服务和门店')
    return
  }
  try {
    await appointmentStore.createAppointment(form.value)
    dialog.value = false
    ElMessage.success('预约已提交并保存到数据库')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '预约提交失败')
  }
}

function openDetail(item) {
  selectedAppointment.value = item
  detailDialog.value = true
}

function openCancel(item) {
  cancelTarget.value = item
  cancelOption.value = cancellationOptions[0]
  cancelDetail.value = ''
  cancelDialog.value = true
}

async function submitCancel() {
  if (!cancelTarget.value) return
  if (cancelOption.value === '其他' && !cancelDetail.value.trim()) {
    ElMessage.warning('请填写取消原因')
    return
  }
  const reason = cancelOption.value === '其他'
    ? `其他：${cancelDetail.value.trim()}`
    : cancelOption.value
  try {
    await appointmentStore.cancelAppointment(cancelTarget.value.id, reason)
    cancelDialog.value = false
    ElMessage.success('预约已取消')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '取消预约失败')
  }
}
</script>

<template>
  <div class="list-page">
    <div class="toolbar-row">
      <div>
        <p class="page-kicker">YOUR CARE HISTORY</p>
        <h2>预约记录 <span>{{ appointmentStore.items.length }}</span></h2>
      </div>
      <el-button class="primary-button" @click="openBooking"><Plus /> 新建预约</el-button>
    </div>

    <div v-if="appointmentStore.items.length" class="appointment-table">
      <div
        v-for="item in appointmentStore.items"
        :key="item.id"
        class="appointment-row appointment-row-clickable"
        role="button"
        tabindex="0"
        @click="openDetail(item)"
        @keydown.enter="openDetail(item)"
      >
        <div class="row-date">
          <strong>{{ item.date.slice(8) }}</strong>
          <span>{{ item.date.slice(0, 7).replace('-', ' / ') }}</span>
        </div>
        <div class="row-details">
          <strong>{{ item.type }}</strong>
          <span><b>{{ item.pet }}</b> · {{ item.store }}</span>
          <small><Clock /> {{ item.time }} <Location /> {{ item.store }}</small>
        </div>
        <div class="row-price">¥{{ item.price }}</div>
        <div :class="['status-pill', statusMap[item.status][1]]">{{ statusMap[item.status][0] }}</div>
        <el-dropdown v-if="!['completed', 'cancelled'].includes(item.status)" trigger="click" @click.stop>
          <el-button text :icon="MoreFilled" aria-label="更多操作" @click.stop />
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="openCancel(item)">取消预约</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
    <el-empty v-else description="暂无预约记录" />

    <el-dialog v-model="dialog" title="新建预约" width="460px">
      <el-form :model="form" label-position="top">
        <el-form-item label="选择毛孩子">
          <el-select v-model="form.petId" placeholder="请选择">
            <el-option v-for="pet in pets" :key="pet.id" :label="pet.name" :value="pet.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="护理项目">
          <el-select v-model="form.serviceId" placeholder="请选择">
            <el-option
              v-for="service in services"
              :key="service.id"
              :label="`${service.name} · ¥${service.price}`"
              :value="service.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="门店">
          <el-select v-model="form.storeName" placeholder="请选择">
            <el-option v-for="store in stores" :key="store.id" :label="store.name" :value="store.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期">
          <el-date-picker v-model="form.date" type="date" value-format="YYYY-MM-DD" :disabled-date="(date) => date < new Date().setHours(0, 0, 0, 0)" />
        </el-form-item>
        <el-form-item label="时间">
          <el-time-select v-model="form.time" start="09:00" step="00:30" end="18:00" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.notes" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button class="primary-button" @click="submit">提交预约</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailDialog" title="预约详情" width="520px">
      <el-descriptions v-if="selectedAppointment" :column="2" border>
        <el-descriptions-item label="护理项目">{{ selectedAppointment.type }}</el-descriptions-item>
        <el-descriptions-item label="毛孩子">{{ selectedAppointment.pet }}</el-descriptions-item>
        <el-descriptions-item label="预约门店">{{ selectedAppointment.store }}</el-descriptions-item>
        <el-descriptions-item label="预约时间">{{ selectedAppointment.date }} {{ selectedAppointment.time }}</el-descriptions-item>
        <el-descriptions-item label="预约金额">¥{{ selectedAppointment.price }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">
          <span :class="['status-pill', statusMap[selectedAppointment.status]?.[1]]">
            {{ statusMap[selectedAppointment.status]?.[0] || selectedAppointment.status }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="用户备注" :span="2">
          {{ selectedAppointment.notes || '未填写备注' }}
        </el-descriptions-item>
        <el-descriptions-item v-if="selectedAppointment.cancellationReason" label="取消原因" :span="2">
          {{ selectedAppointment.cancellationReason }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailDialog = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="cancelDialog" title="取消预约" width="480px">
      <el-form label-position="top">
        <el-form-item label="请选择取消原因">
          <el-radio-group v-model="cancelOption" class="cancel-reason-options">
            <el-radio v-for="option in cancellationOptions" :key="option" :label="option">
              {{ option }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="cancelOption === '其他'" label="请补充说明">
          <el-input
            v-model="cancelDetail"
            type="textarea"
            :rows="4"
            maxlength="255"
            show-word-limit
            placeholder="请告诉我们取消预约的具体原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelDialog = false">暂不取消</el-button>
        <el-button class="primary-button" @click="submitCancel">确认取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>
