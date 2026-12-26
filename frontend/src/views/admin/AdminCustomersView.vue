<script setup>
import { computed, onMounted, ref } from 'vue'
import { MoreFilled, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../../services/api'
import { formatPetAge } from '../../stores/pets'
import { APPOINTMENT_STATUS_META } from '../../stores/appointments'

const search = ref('')
const customers = ref([])
const loading = ref(false)
const drawerOpen = ref(false)
const activeCustomer = ref(null)

const statusConvert = {
  BOOKED: 'pending',
  CONFIRMED: 'confirmed',
  COMPLETED: 'completed',
  CANCELLED: 'cancelled',
  NO_SHOW: 'noshow'
}

const filteredCustomers = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  if (!keyword) return customers.value
  return customers.value.filter((customer) =>
    [customer.name, customer.phone, customer.email, customer.address, (customer.pets || []).join(' '), customer.last]
      .filter(Boolean).join(' ').toLowerCase().includes(keyword)
  )
})

onMounted(loadCustomers)

async function loadCustomers() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/customers')
    customers.value = (data.data || []).map((customer) => ({
      ...customer,
      pets: customer.pets || [],
      petDetails: customer.petDetails || [],
      recentAppointments: customer.recentAppointments || [],
      spent: Number(customer.spent) || 0,
      last: customer.lastVisit ? customer.lastVisit.slice(0, 10) : '暂无完单'
    }))
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '客户列表加载失败')
  } finally { loading.value = false }
}

function openCustomerDrawer(customer) { activeCustomer.value = customer; drawerOpen.value = true }
function statusMeta(rawStatus) { return APPOINTMENT_STATUS_META[statusConvert[rawStatus] || 'pending'] || APPOINTMENT_STATUS_META.pending }

async function handleCommand(command, customer) {
  if (command === 'detail') { openCustomerDrawer(customer); return }
  const text = command === 'copy-phone' ? customer.phone : String(customer.id)
  try {
    await navigator.clipboard.writeText(text || '')
    ElMessage.success(command === 'copy-phone' ? '已复制手机号' : '已复制会员编号')
  } catch { ElMessage.info(text || '暂无内容') }
}
</script>

<template>
  <div class="list-page">
    <div class="toolbar-row">
      <h2>客户与宠物 <span>{{ filteredCustomers.length }}</span></h2>
      <el-input v-model="search" class="customer-search" placeholder="搜索姓名、手机、邮箱或宠物名" :prefix-icon="Search" clearable />
    </div>

    <div v-loading="loading">
      <div v-if="filteredCustomers.length" class="admin-table admin-customers-table">
        <div class="table-head">
          <span>家长信息</span>
          <span>名下宠物</span>
          <span>完单次数</span>
          <span>累计消费</span>
          <span>最近完单</span>
          <span>操作</span>
        </div>

        <div v-for="customer in filteredCustomers" :key="customer.id" class="table-row table-row-clickable" @click="openCustomerDrawer(customer)">
          <div class="customer-cell">
            <span class="avatar">{{ (customer.name || '客').slice(0, 1) }}</span>
            <div>
              <strong>{{ customer.name }}</strong>
              <small>{{ customer.phone || '未填手机' }}</small>
            </div>
          </div>
          <div>
            <strong>{{ customer.pets.length ? customer.pets.join('、') : '暂未建档' }}</strong>
            <small v-if="customer.petDetails.length">{{ customer.petDetails.length }} 份档案</small>
          </div>
          <div>
            <strong>{{ customer.visits }} 次</strong>
            <small>共 {{ customer.totalBookings ?? customer.visits }} 单</small>
          </div>
          <strong class="tabular" style="color: var(--spruce);">¥{{ customer.spent.toFixed(2) }}</strong>
          <span class="tabular">{{ customer.last }}</span>
          <div @click.stop>
            <el-dropdown trigger="click" @command="(command) => handleCommand(command, customer)">
              <el-button text :icon="MoreFilled" aria-label="更多操作" />
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="detail">查看完整档案</el-dropdown-item>
                  <el-dropdown-item command="copy-phone">复制手机号</el-dropdown-item>
                  <el-dropdown-item command="copy-id">复制会员编号</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </div>

      <el-empty v-else-if="!loading" description="没有匹配的客户记录" />
    </div>

    <el-drawer v-model="drawerOpen" title="客户与宠物档案" size="480px">
      <div v-if="activeCustomer" style="display: grid; gap: 20px;">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="姓名"><strong>{{ activeCustomer.name }}</strong>（MC{{ String(activeCustomer.id).padStart(8, '0') }}）</el-descriptions-item>
          <el-descriptions-item label="手机">{{ activeCustomer.phone || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ activeCustomer.email || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="地址">{{ activeCustomer.address || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="消费汇总">完单 <strong>{{ activeCustomer.visits }}</strong> 次，实收 <strong style="color: var(--spruce);">¥{{ activeCustomer.spent.toFixed(2) }}</strong></el-descriptions-item>
        </el-descriptions>

        <div>
          <div style="font-size: 13.5px; font-weight: 700; margin-bottom: 10px;">宠物档案（{{ activeCustomer.petDetails.length }}）</div>
          <div v-if="activeCustomer.petDetails.length" style="display: grid; gap: 10px;">
            <div v-for="pet in activeCustomer.petDetails" :key="pet.id" class="care-report-box" style="margin-top: 0;">
              <div style="display: flex; align-items: center; justify-content: space-between;">
                <strong>{{ pet.name }}（{{ [pet.species, pet.breed].filter(Boolean).join(' / ') }}）</strong>
                <span class="pet-tag">{{ pet.sterilized ? '已绝育' : '未绝育' }}</span>
              </div>
              <div style="font-size: 12.5px; color: var(--muted); margin: 4px 0 6px;">
                {{ formatPetAge(pet.ageYears, pet.ageMonths) }}，{{ pet.weight || '体重未填' }}，{{ pet.gender || '性别未填' }}
              </div>
              <p>{{ pet.notes || '暂无特殊洗护备注' }}</p>
            </div>
          </div>
          <el-empty v-else description="暂无宠物档案" :image-size="60" />
        </div>

        <div v-if="activeCustomer.recentAppointments.length">
          <div style="font-size: 13.5px; font-weight: 700; margin-bottom: 10px;">近期预约</div>
          <div style="display: grid; gap: 8px;">
            <div v-for="appt in activeCustomer.recentAppointments" :key="appt.id" style="background: var(--chalk); border: 1px solid var(--rule); border-radius: 8px; padding: 12px 14px; font-size: 13px;">
              <div style="display: flex; justify-content: space-between; align-items: center;">
                <strong>{{ appt.petName }}（{{ appt.serviceName }}，¥{{ appt.price }}）</strong>
                <span :class="['status-pill', statusMeta(appt.status).pillClass]">{{ statusMeta(appt.status).label }}</span>
              </div>
              <div style="color: var(--muted); font-size: 12px; margin-top: 4px;">
                {{ new Date(appt.scheduledAt).toLocaleString('zh-CN') }}，{{ appt.storeName }}
              </div>
              <div v-if="appt.groomerNote" style="color: var(--spruce-deep); font-size: 12.5px; margin-top: 6px;">
                小结：{{ appt.groomerNote }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>
