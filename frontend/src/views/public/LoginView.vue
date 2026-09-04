<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Star, ArrowRight, Lock, Message } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
const formRef = ref()
const form = reactive({ username: '', password: '' }); const loading = ref(false); const auth = useAuthStore(); const router = useRouter(); const route = useRoute()
const rules = {
  username: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
onMounted(() => {
  if (route.query.expired) ElMessage.warning('登录已过期，请重新登录')
})
async function submit() {
  try {
    await formRef.value.validate()
    loading.value = true
    await auth.login(form)
    router.push(route.query.redirect || (auth.role === 'admin' ? '/admin/dashboard' : '/app/overview'))
  } catch (error) {
    if (error?.response) ElMessage.error(error.response.data?.message || '登录失败，请检查邮箱和密码')
  } finally {
    loading.value = false
  }
}
function fillAdmin() { form.username = 'admin@petservice.local'; form.password = 'Admin123!' }
</script>
<template>
  <div class="auth-page">
    <div class="auth-panel">
      <RouterLink class="brand auth-brand" to="/"><span class="brand-mark"><Star /></span>毛球管家</RouterLink>
      <div class="eyebrow">WELCOME BACK</div>
      <h1>欢迎回来，<br /><em>继续照顾它。</em></h1>
      <p class="auth-copy">登录后可以查看预约、管理毛孩子档案，以及获得更贴心的护理建议。</p>
      <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="submit">
        <el-form-item prop="username"><el-input v-model="form.username" size="large" placeholder="邮箱" :prefix-icon="Message" /></el-form-item>
        <el-form-item prop="password"><el-input v-model="form.password" size="large" type="password" show-password placeholder="登录密码" :prefix-icon="Lock" /></el-form-item>
        <el-button native-type="submit" :loading="loading" class="primary-button full-button">登录 <ArrowRight /></el-button>
      </el-form>
      <p class="auth-switch">还没有账号？<RouterLink :to="{ name: 'register', query: route.query.redirect ? { redirect: route.query.redirect } : {} }">免费注册</RouterLink></p>
      <div class="demo-hint"><span>演示账号</span><button @click="fillAdmin">admin@petservice.local / Admin123!</button><button @click="form.username = 'user@petservice.local'; form.password = 'User123!'">user@petservice.local / User123!</button></div>
    </div>
    <div class="auth-side"><div class="auth-quote">真正的护理，<br /><em>是让它感到被理解。</em></div></div>
  </div>
</template>
