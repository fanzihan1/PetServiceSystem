<script setup>
import { reactive } from 'vue'
import { Check, Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '../../stores/auth'
const auth = useAuthStore(); const form = reactive({ name: auth.user?.name, phone: auth.user?.phone, email: 'xiaoman@example.com', address: '杭州市滨江区' })
</script>
<template><div class="profile-page"><div class="profile-intro"><div class="profile-avatar">周</div><div><p class="page-kicker">YOUR PROFILE</p><h2>{{ auth.user?.name }}</h2><span>会员编号 · MC2026080138</span></div></div><div class="profile-form-wrap"><div class="section-title"><div><div class="eyebrow">BASIC INFORMATION</div><h2>基本资料</h2></div><el-button class="plain-action"><Check /> 已保存</el-button></div><el-form :model="form" label-position="top" class="profile-form"><el-form-item label="姓名"><el-input v-model="form.name" :prefix-icon="User" /></el-form-item><el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item><el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item><el-form-item label="常用地址"><el-input v-model="form.address" /></el-form-item></el-form><el-divider /><div class="security-row"><div><strong><Lock /> 账户安全</strong><span>登录密码、绑定设备与通知设置</span></div><el-button text>管理 <span>›</span></el-button></div></div></div></template>
