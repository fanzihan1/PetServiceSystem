<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { Calendar, Clock, EditPen, Location, MoreFilled, Plus, Star } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { useAppointmentsStore, APPOINTMENT_STATUS_META } from '../../stores/appointments'
import { usePetsStore } from '../../stores/pets'
import { useServicesStore } from '../../stores/services'
import { useStoresStore } from '../../stores/stores'

const appointmentStore = useAppointmentsStore()
const petsStore = usePetsStore()
const serviceStore = useServicesStore()
const storesStore = useStoresStore()
const route = useRoute()
const router = useRouter()

function localDateOffset(days = 1) {
  const date = new Date()
  date.setDate(date.getDate() + days)
  const offset = date.getTimezoneOffset() * 60 * 1000
  return new Date(date.getTime() - offset).toISOString().slice(0, 10)
}

const activeTab = ref('all')
const tabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待确认' },
  { key: 'confirmed', label: '已确认' },
  { key: 'completed', label: '已完成' },
  { key: 'cancelled', label: '已取消' }
]

const filteredAppointments = computed(() => {
  if (activeTab.value === 'all') return appointmentStore.items
  return appointmentStore.items.filter((item) => item.status === activeTab.value)
})
function countForTab(key) {
  return key === 'all' ? appointmentStore.items.length : appointmentStore.items.filter((i) => i.status === key).length
}
function statusMeta(status) {
  return APPOINTMENT_STATUS_META[status] || APPOINTMENT_STATUS_META.pending
}

const pets = computed(() => petsStore.items)
const services = computed(() => serviceStore.activeServices)
const stores = computed(() => storesStore.items)

const bookingDialog = ref(false)
const submitting = ref(false)
const slotsLoading = ref(false)
const availability = ref(null)
const form = ref({ petId: null, serviceId: null, storeName: '', date: localDateOffset(1), time: '10:00', notes: '' })

const rescheduleDialog = ref(false)
const rescheduleTarget = ref(null)
const rescheduleAvailability = ref(null)
const rescheduleSlotsLoading = ref(false)
const rescheduleForm = ref({ storeName: '', date: localDateOffset(1), time: '10:00', notes: '' })

const detailDialog = ref(false)
const selectedAppointment = ref(null)

const cancellationOptions = ['临时行程变动', '想更换门店或项目', '宠物当前状态不适合洗护', '其他原因']
const cancelDialog = ref(false)
const cancelTarget = ref(null)
const cancelOption = ref(cancellationOptions[0])
const cancelDetail = ref('')

const reviewDialog = ref(false)
const reviewTarget = ref(null)
const reviewForm = ref({ rating: 5, comment: '' })
const reviewQuickTags = ['美容师很耐心', '造型好看', '环境干净透明', '护理小结详细', '基本没应激']

onMounted(async () => {
  try {
    await Promise.all([appointmentStore.loadMine(), petsStore.load(), serviceStore.load(), storesStore.load()])
    setDefaults()
    if (route.query.serviceId || route.query.store || route.query.petId || route.query.book) openBooking()
  } catch {
    ElMessage.error('预约数据加载失败，请刷新重试')
  }
})

watch([pets, services, stores], setDefaults, { immediate: true })

watch(
  () => [bookingDialog.value, form.value.storeName, form.value.serviceId, form.value.date],
  async ([isOpen, storeName, serviceId, date]) => {
    if (!isOpen || !storeName || !date) return
    slotsLoading.value = true
    try {
      const res = await appointmentStore.fetchAvailability({ storeName, serviceId, date })
      availability.value = res
      const firstOpen = res?.slots?.find((s) => s.available)
      const currentValid = res?.slots?.some((s) => s.time === form.value.time && s.available)
      if (!currentValid && firstOpen) form.value.time = firstOpen.time
    } catch { availability.value = null } finally { slotsLoading.value = false }
  }
)

watch(
  () => [rescheduleDialog.value, rescheduleForm.value.storeName, rescheduleForm.value.date],
  async ([isOpen, storeName, date]) => {
    if (!isOpen || !storeName || !date || !rescheduleTarget.value) return
    rescheduleSlotsLoading.value = true
    try {
      const res = await appointmentStore.fetchAvailability({
        storeName,
        serviceId: rescheduleTarget.value.serviceId,
        date,
        excludeAppointmentId: rescheduleTarget.value.id
      })
      rescheduleAvailability.value = res
      const firstOpen = res?.slots?.find((s) => s.available)
      const currentValid = res?.slots?.some((s) => s.time === rescheduleForm.value.time && s.available)
      if (!currentValid && firstOpen) rescheduleForm.value.time = firstOpen.time
    } catch { rescheduleAvailability.value = null } finally { rescheduleSlotsLoading.value = false }
  }
)

function setDefaults() {
  if (!form.value.petId && pets.value.length) form.value.petId = pets.value[0].id
  if (!form.value.serviceId && services.value.length) form.value.serviceId = services.value[0].id
  if (!form.value.storeName && stores.value.length) form.value.storeName = stores.value[0].name
  if (route.query.petId && pets.value.some((p) => p.id === Number(route.query.petId))) form.value.petId = Number(route.query.petId)
  if (route.query.serviceId && services.value.some((i) => i.id === Number(route.query.serviceId))) form.value.serviceId = Number(route.query.serviceId)
  if (route.query.store && stores.value.some((i) => i.name === route.query.store)) form.value.storeName = route.query.store
}

function openBooking(prefill = null) {
  setDefaults()
  if (!pets.value.length) {
    ElMessage.info('请先添加一只宠物，再发起预约')
    router.push('/app/pets')
    return
  }
  if (prefill) {
    if (prefill.petId && pets.value.some((p) => p.id === prefill.petId)) form.value.petId = prefill.petId
    if (prefill.serviceId && services.value.some((s) => s.id === prefill.serviceId)) form.value.serviceId = prefill.serviceId
    if (prefill.store && stores.value.some((st) => st.name === prefill.store)) form.value.storeName = prefill.store
  }
  bookingDialog.value = true
}

async function submitBooking() {
  if (!form.value.petId || !form.value.serviceId || !form.value.storeName || !form.value.date || !form.value.time) {
    ElMessage.warning('请完整选择宠物、服务、门店和时段')
    return
  }
  submitting.value = true
  try {
    await appointmentStore.createAppointment(form.value)
    bookingDialog.value = false
    ElMessage.success('预约已提交，门店将尽快确认')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '预约提交失败')
  } finally { submitting.value = false }
}

function openDetail(item) { selectedAppointment.value = item; detailDialog.value = true }
function openReschedule(item) {
  detailDialog.value = false
  rescheduleTarget.value = item
  rescheduleForm.value = {
    storeName: item.store,
    date: new Date(item.scheduledAt) > new Date() ? item.date : localDateOffset(1),
    time: item.time,
    notes: item.notes || ''
  }
  rescheduleDialog.value = true
}

async function submitReschedule() {
  if (!rescheduleTarget.value) return
  submitting.value = true
  try {
    const updated = await appointmentStore.rescheduleAppointment(rescheduleTarget.value.id, rescheduleForm.value)
    if (selectedAppointment.value?.id === updated.id) selectedAppointment.value = updated
    rescheduleDialog.value = false
    ElMessage.success('已完成改期')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '改期失败')
  } finally { submitting.value = false }
}

function openCancel(item) {
  detailDialog.value = false
  cancelTarget.value = item
  cancelOption.value = cancellationOptions[0]
  cancelDetail.value = ''
  cancelDialog.value = true
}

async function submitCancel() {
  if (!cancelTarget.value) return
  if (cancelOption.value === '其他原因' && !cancelDetail.value.trim()) {
    ElMessage.warning('请填写具体原因')
    return
  }
  const reason = cancelOption.value === '其他原因' ? `其他：${cancelDetail.value.trim()}` : cancelOption.value
  submitting.value = true
  try {
    const updated = await appointmentStore.cancelAppointment(cancelTarget.value.id, reason)
    if (selectedAppointment.value?.id === updated.id) selectedAppointment.value = updated
    cancelDialog.value = false
    ElMessage.success('预约已取消')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '取消失败')
  } finally { submitting.value = false }
}

function openReview(item) {
  detailDialog.value = false
  reviewTarget.value = item
  reviewForm.value = { rating: item.rating || 5, comment: item.reviewComment || '' }
  reviewDialog.value = true
}

function appendReviewTag(tag) {
  if (!reviewForm.value.comment.includes(tag)) {
    reviewForm.value.comment = reviewForm.value.comment ? `${reviewForm.value.comment}，${tag}` : tag
  }
}

async function submitReview() {
  if (!reviewTarget.value) return
  if (!reviewForm.value.comment.trim()) {
    ElMessage.warning('请写下体验评价')
    return
  }
  submitting.value = true
  try {
    const updated = await appointmentStore.reviewAppointment(reviewTarget.value.id, reviewForm.value)
    if (selectedAppointment.value?.id === updated.id) selectedAppointment.value = updated
    reviewDialog.value = false
    ElMessage.success('评价已发布')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '评价提交失败')
  } finally { submitting.value = false }
}
</script>

<template>
  <div v-loading="appointmentStore.loading" class="list-page">
    <div class="toolbar-row">
      <h2>预约记录 <span>{{ appointmentStore.items.length }}</span></h2>
      <el-button class="primary-button small-button" @click="openBooking()">
        <Plus /> 新建预约
      </el-button>
    </div>

    <div class="status-tabs">
      <button v-for="tab in tabs" :key="tab.key" type="button" class="status-tab" :class="{ active: activeTab === tab.key }" @click="activeTab = tab.key">
        {{ tab.label }} <small>{{ countForTab(tab.key) }}</small>
      </button>
    </div>

    <div v-if="filteredAppointments.length" class="appointment-table">
      <div
        v-for="item in filteredAppointments"
        :key="item.id"
        class="appointment-row appointment-row-clickable"
        role="button"
        tabindex="0"
        @click="openDetail(item)"
        @keydown.enter="openDetail(item)"
      >
        <div class="row-date">
          <strong>{{ item.date.slice(8) }}</strong>
          <span>{{ item.date.slice(0, 7).replace('-', '/') }}</span>
        </div>

        <div class="row-details">
          <strong>{{ item.type }}</strong>
          <span class="row-sub">
            {{ item.pet }}
            <template v-if="item.groomerNote">，含护理小结</template>
            <template v-if="item.rating">，<em style="color: var(--marigold-ink); font-style: normal;">{{ item.rating }} 星评价</em></template>
          </span>
          <small>
            <span><Clock /> {{ item.time }}（约 {{ item.durationMinutes }} 分钟）</span>
            <span><Location /> {{ item.store }}</span>
          </small>
        </div>

        <div class="row-price">¥{{ item.price }}</div>
        <div :class="['status-pill', statusMeta(item.status).pillClass]">{{ statusMeta(item.status).label }}</div>

        <div class="row-actions" @click.stop>
          <el-button v-if="item.status === 'completed' && !item.rating" size="small" class="secondary-button" style="height: 32px; padding: 0 12px !important;" @click="openReview(item)">
            评价
          </el-button>
          <el-dropdown trigger="click">
            <el-button text :icon="MoreFilled" aria-label="更多操作" />
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="openDetail(item)">查看详情</el-dropdown-item>
                <el-dropdown-item v-if="['pending', 'confirmed'].includes(item.status)" @click="openReschedule(item)">
                  <Calendar /> 改期或换店
                </el-dropdown-item>
                <el-dropdown-item v-if="item.status === 'completed'" @click="openReview(item)">
                  <Star /> {{ item.rating ? '修改评价' : '发表评价' }}
                </el-dropdown-item>
                <el-dropdown-item v-if="['completed', 'cancelled', 'noshow'].includes(item.status)" @click="openBooking({ petId: item.petId, serviceId: item.serviceId, store: item.store })">
                  再次预约
                </el-dropdown-item>
                <el-dropdown-item v-if="['pending', 'confirmed'].includes(item.status)" divided @click="openCancel(item)">
                  <span style="color: var(--danger);">取消预约</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </div>

    <el-empty v-else-if="!appointmentStore.loading" description="该分类下暂无预约记录">
      <el-button class="primary-button small-button" @click="openBooking()">新建预约</el-button>
    </el-empty>

    <el-dialog v-model="bookingDialog" title="新建预约" width="540px">
      <el-form :model="form" label-position="top">
        <div class="register-grid">
          <el-form-item label="毛孩子">
            <el-select v-model="form.petId" placeholder="选择宠物">
              <el-option v-for="pet in pets" :key="pet.id" :label="`${pet.name}（${pet.breed || pet.species}）`" :value="pet.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="门店">
            <el-select v-model="form.storeName" placeholder="选择门店">
              <el-option v-for="store in stores" :key="store.id" :label="`${store.name}（${store.businessHours}）`" :value="store.name" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="护理项目">
          <el-select v-model="form.serviceId" placeholder="选择项目">
            <el-option v-for="service in services" :key="service.id" :label="`${service.name} ¥${service.price}（约 ${service.durationMinutes} 分钟）`" :value="service.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="到店日期">
          <el-date-picker v-model="form.date" type="date" value-format="YYYY-MM-DD" style="width: 100%" :clearable="false" :disabled-date="(date) => date < new Date().setHours(0, 0, 0, 0)" />
        </el-form-item>
        <el-form-item label="可选时段">
          <div v-loading="slotsLoading" class="slot-grid-wrap">
            <template v-if="availability?.slots?.length">
              <div class="slot-grid-meta">
                <span>营业 {{ availability.businessHours }}，并行 {{ availability.capacity }} 席</span>
                <span>耗时约 {{ availability.durationMinutes }} 分钟</span>
              </div>
              <div class="slot-grid">
                <button v-for="slot in availability.slots" :key="slot.time" type="button" class="slot-btn" :class="{ selected: form.time === slot.time && slot.available }" :disabled="!slot.available" @click="form.time = slot.time">
                  <strong>{{ slot.time }}</strong>
                  <small>{{ slot.available ? `余 ${slot.remainingSlots} 席` : slot.reason }}</small>
                </button>
              </div>
            </template>
            <el-time-select v-else v-model="form.time" start="09:00" step="00:30" end="18:00" style="width: 100%" />
          </div>
        </el-form-item>
        <el-form-item label="备注（选填）">
          <el-input v-model="form.notes" type="textarea" :rows="2" maxlength="500" placeholder="例如：希望头型剪圆一点、怕吹风机高档" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bookingDialog = false">取消</el-button>
        <el-button class="primary-button small-button" :loading="submitting" @click="submitBooking">确认预约</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rescheduleDialog" title="改期或更换门店" width="520px">
      <el-form :model="rescheduleForm" label-position="top">
        <el-form-item label="门店">
          <el-select v-model="rescheduleForm.storeName">
            <el-option v-for="store in stores" :key="store.id" :label="store.name" :value="store.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="新的日期">
          <el-date-picker v-model="rescheduleForm.date" type="date" value-format="YYYY-MM-DD" style="width: 100%" :clearable="false" :disabled-date="(date) => date < new Date().setHours(0, 0, 0, 0)" />
        </el-form-item>
        <el-form-item label="新的时段">
          <div v-loading="rescheduleSlotsLoading" class="slot-grid-wrap">
            <div v-if="rescheduleAvailability?.slots?.length" class="slot-grid">
              <button v-for="slot in rescheduleAvailability.slots" :key="slot.time" type="button" class="slot-btn" :class="{ selected: rescheduleForm.time === slot.time && slot.available }" :disabled="!slot.available" @click="rescheduleForm.time = slot.time">
                <strong>{{ slot.time }}</strong>
                <small>{{ slot.available ? `余 ${slot.remainingSlots} 席` : slot.reason }}</small>
              </button>
            </div>
            <el-time-select v-else v-model="rescheduleForm.time" start="09:00" step="00:30" end="18:00" />
          </div>
        </el-form-item>
        <el-form-item label="更新备注">
          <el-input v-model="rescheduleForm.notes" type="textarea" :rows="2" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rescheduleDialog = false">取消</el-button>
        <el-button class="primary-button small-button" :loading="submitting" @click="submitReschedule">确认改期</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailDialog" title="预约详情" width="560px">
      <template v-if="selectedAppointment">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="单号">#{{ selectedAppointment.id }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <span :class="['status-pill', statusMeta(selectedAppointment.status).pillClass]">{{ statusMeta(selectedAppointment.status).label }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="项目">{{ selectedAppointment.type }}</el-descriptions-item>
          <el-descriptions-item label="宠物">{{ selectedAppointment.pet }}</el-descriptions-item>
          <el-descriptions-item label="门店">{{ selectedAppointment.store }}</el-descriptions-item>
          <el-descriptions-item label="时间">{{ selectedAppointment.date }} {{ selectedAppointment.time }}</el-descriptions-item>
          <el-descriptions-item label="预计耗时">约 {{ selectedAppointment.durationMinutes }} 分钟</el-descriptions-item>
          <el-descriptions-item label="金额"><strong>¥{{ selectedAppointment.price }}</strong></el-descriptions-item>
          <el-descriptions-item label="家长备注" :span="2">{{ selectedAppointment.notes || '未填写' }}</el-descriptions-item>
          <el-descriptions-item v-if="selectedAppointment.groomerNote" label="美容师小结" :span="2">
            <div style="color: var(--spruce-deep); font-weight: 500;">{{ selectedAppointment.groomerNote }}</div>
          </el-descriptions-item>
          <el-descriptions-item v-if="selectedAppointment.rating" label="我的评价" :span="2">
            <div style="color: var(--marigold-ink); margin-bottom: 4px;">{{ '★'.repeat(selectedAppointment.rating) }}（{{ selectedAppointment.rating }} 分）</div>
            <div>{{ selectedAppointment.reviewComment }}</div>
          </el-descriptions-item>
          <el-descriptions-item v-if="selectedAppointment.cancellationReason" label="取消原因" :span="2">{{ selectedAppointment.cancellationReason }}</el-descriptions-item>
        </el-descriptions>
      </template>
      <template #footer>
        <div style="display: flex; justify-content: space-between; width: 100%; flex-wrap: wrap; gap: 8px;">
          <div>
            <el-button v-if="selectedAppointment && ['pending', 'confirmed'].includes(selectedAppointment.status)" text style="color: var(--danger);" @click="openCancel(selectedAppointment)">
              取消预约
            </el-button>
          </div>
          <div style="display: flex; gap: 8px;">
            <el-button v-if="selectedAppointment && ['pending', 'confirmed'].includes(selectedAppointment.status)" class="secondary-button small-button" @click="openReschedule(selectedAppointment)">
              <EditPen /> 改期
            </el-button>
            <el-button v-if="selectedAppointment && selectedAppointment.status === 'completed'" class="primary-button small-button" @click="openReview(selectedAppointment)">
              <Star /> {{ selectedAppointment.rating ? '修改评价' : '发表评价' }}
            </el-button>
            <el-button @click="detailDialog = false">关闭</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="cancelDialog" title="取消预约" width="460px">
      <el-form label-position="top">
        <el-form-item label="取消原因">
          <el-radio-group v-model="cancelOption" class="cancel-reason-options">
            <el-radio v-for="option in cancellationOptions" :key="option" :value="option">{{ option }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="cancelOption === '其他原因'" label="补充说明">
          <el-input v-model="cancelDetail" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="请说明原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelDialog = false">暂不取消</el-button>
        <el-button class="primary-button small-button" :loading="submitting" @click="submitCancel">确认取消</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reviewDialog" title="评价本次体验" width="500px">
      <el-form :model="reviewForm" label-position="top">
        <el-form-item label="满意度评分">
          <el-rate v-model="reviewForm.rating" show-text :texts="['待改进', '一般', '满意', '很满意', '非常推荐']" />
        </el-form-item>
        <el-form-item label="快捷标签">
          <div style="display: flex; flex-wrap: wrap; gap: 8px;">
            <button v-for="tag in reviewQuickTags" :key="tag" type="button" class="category-pill" style="padding: 4px 11px; font-size: 12px;" @click="appendReviewTag(tag)">
              {{ tag }}
            </button>
          </div>
        </el-form-item>
        <el-form-item label="体验感受">
          <el-input v-model="reviewForm.comment" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="说说门店环境、美容师手法或毛孩子回家后的状态" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialog = false">取消</el-button>
        <el-button class="primary-button small-button" :loading="submitting" @click="submitReview">发布评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>
