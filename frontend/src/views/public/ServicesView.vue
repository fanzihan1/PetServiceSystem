<script setup>
import { useRouter } from 'vue-router'
import { ArrowRight, Clock, Check } from '@element-plus/icons-vue'
import { services } from '../../data/mock'
const router = useRouter()
</script>
<template>
  <div class="public-page container"><div class="page-intro"><div class="eyebrow">SERVICES & CARE</div><h1>每一项服务，<br /><em>都从了解开始。</em></h1><p>我们把专业流程拆成清晰、可选择的护理方案，让你更容易为毛孩子做出合适的决定。</p></div><div class="service-list"><article v-for="service in services" :key="service.id" class="service-detail"><div class="detail-color" :style="{ background: service.color }"></div><div class="detail-main"><div class="eyebrow">{{ service.category }}</div><h2>{{ service.name }}</h2><p>{{ service.description }}</p><div class="detail-includes"><span><Check /> 专属护理记录</span><span><Check /> 用品单独消毒</span><span><Check /> 服务后建议</span></div></div><div class="detail-aside"><strong>¥{{ service.price }}</strong><span><Clock /> {{ service.duration }}</span><el-button class="primary-button small-button" @click="router.push('/login')">预约 <ArrowRight /></el-button></div></article></div></div>
</template>
