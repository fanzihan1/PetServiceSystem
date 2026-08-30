<script setup>
import { ref } from 'vue'
import { Search, Filter, MoreFilled } from '@element-plus/icons-vue'
import { useAppointmentsStore } from '../../stores/appointments'
const store = useAppointmentsStore(); const search = ref(''); const statusMap = { confirmed: ['已确认', 'confirmed'], pending: ['待确认', 'pending'], completed: ['已完成', 'completed'], cancelled: ['已取消', 'cancelled'] }
</script>
<template><div class="list-page"><div class="toolbar-row"><div><p class="page-kicker">STORE OPERATIONS</p><h2>预约管理 <span>{{ store.items.length + 71 }}</span></h2></div><div class="toolbar-actions"><el-input v-model="search" placeholder="搜索客户或宠物" :prefix-icon="Search" /><el-button :icon="Filter">筛选</el-button></div></div><div class="admin-table"><div class="table-head"><span>预约信息</span><span>客户 / 宠物</span><span>时间与门店</span><span>金额</span><span>状态</span><span></span></div><div v-for="item in store.items" :key="item.id" class="table-row"><div><strong>{{ item.type }}</strong><small>{{ item.id }}</small></div><div><strong>{{ item.pet }}</strong><small>周小满</small></div><div><strong>{{ item.date }} {{ item.time }}</strong><small>{{ item.store }}</small></div><b>¥{{ item.price }}</b><span :class="['status-pill', statusMap[item.status][1]]">{{ statusMap[item.status][0] }}</span><el-button text :icon="MoreFilled" aria-label="更多操作" /></div></div></div></template>
