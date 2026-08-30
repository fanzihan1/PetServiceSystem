<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Star, ArrowRight, Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
const form = reactive({ username: '', password: '' }); const loading = ref(false); const auth = useAuthStore(); const router = useRouter(); const route = useRoute()
async function submit() {
  loading.value = true
  try {
    await auth.login(form)
    router.push(route.query.redirect || (auth.role === 'admin' ? '/admin/dashboard' : '/app/overview'))
  } catch (error) {
    ElMessage.error('登录失败，请检查账号密码')
  } finally {
    loading.value = false
  }
}
function fillAdmin() { form.username = 'admin@petservice.local'; form.password = 'Admin123!' }
</script>
<template><div class="auth-page"><div class="auth-panel"><RouterLink class="brand auth-brand" to="/"><span class="brand-mark"><Star /></span>毛球管家</RouterLink><div class="eyebrow">WELCOME BACK</div><h1>欢迎回来，<br /><em>继续照顾它。</em></h1><p class="auth-copy">登录后可以查看预约、管理毛孩子档案，以及获得更贴心的护理建议。</p><el-form :model="form" @submit.prevent="submit"><el-form-item><el-input v-model="form.username" size="large" placeholder="邮箱 / 用户名" :prefix-icon="User" /></el-form-item><el-form-item><el-input v-model="form.password" size="large" type="password" show-password placeholder="登录密码" :prefix-icon="Lock" /></el-form-item><el-button native-type="submit" :loading="loading" class="primary-button full-button">登录 <ArrowRight /></el-button></el-form><div class="demo-hint"><span>演示账号</span><button @click="fillAdmin">admin@petservice.local / Admin123!</button><button @click="form.username = 'user@petservice.local'; form.password = 'User123!'">user@petservice.local / User123!</button></div></div><div class="auth-side"><div class="auth-quote">“<br />真正的护理，<br /><em>是让它感到被理解。</em><br />”</div><div class="auth-side-pet">🐕</div></div></div></template>
