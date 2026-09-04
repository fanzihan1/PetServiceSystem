<script setup>
import { computed, onMounted, ref } from 'vue'
import { MoreFilled, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../../services/api'

const search = ref('')
const customers = ref([])
const loading = ref(false)

const filteredCustomers = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  if (!keyword) return customers.value
  return customers.value.filter((customer) =>
    [customer.name, customer.phone, customer.pets.join('、'), customer.last]
      .join(' ')
      .toLowerCase()
      .includes(keyword)
  )
})

onMounted(loadCustomers)

async function loadCustomers() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/customers')
    customers.value = (data.data || []).map((customer) => ({
      ...customer,
      spent: Number(customer.spent) || 0,
      last: customer.lastVisit ? customer.lastVisit.slice(0, 10) : '暂无'
    }))
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '客户列表加载失败')
  } finally {
    loading.value = false
  }
}

async function handleCommand(command, customer) {
  const text = command === 'copy-phone' ? customer.phone : String(customer.id)
  try {
    await navigator.clipboard.writeText(text || '')
    ElMessage.success(command === 'copy-phone' ? '手机号已复制' : '客户编号已复制')
  } catch {
    ElMessage.info(text || '暂无可复制内容')
  }
}
</script>

<template>
  <div class="list-page">
    <div class="toolbar-row">
      <div>
        <p class="page-kicker">CUSTOMER RELATIONSHIP</p>
        <h2>客户与宠物 <span>{{ filteredCustomers.length }}</span></h2>
      </div>
      <el-input class="customer-search" v-model="search" placeholder="搜索客户姓名或手机号" :prefix-icon="Search" />
    </div>
    <div v-loading="loading" class="admin-table customer-table">
      <div class="table-head">
        <span>客户</span>
        <span>毛孩子</span>
        <span>护理次数</span>
        <span>累计消费</span>
        <span>最近到店</span>
        <span></span>
      </div>
      <div v-for="customer in filteredCustomers" :key="customer.id" class="table-row">
        <div class="customer-cell">
          <span class="avatar">{{ customer.name.slice(0, 1) }}</span>
          <div>
            <strong>{{ customer.name }}</strong>
            <small>{{ customer.phone || '未填写手机号' }}</small>
          </div>
        </div>
        <div><strong>{{ customer.pets.length ? customer.pets.join('、') : '暂无宠物档案' }}</strong></div>
        <b>{{ customer.visits }} 次</b>
        <strong>¥{{ customer.spent }}</strong>
        <span>{{ customer.last }}</span>
        <el-dropdown trigger="click" @command="(command) => handleCommand(command, customer)">
          <el-button text :icon="MoreFilled" aria-label="更多操作" />
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="copy-phone">复制手机号</el-dropdown-item>
              <el-dropdown-item command="copy-id">复制客户编号</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
  </div>
</template>
