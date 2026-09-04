<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowRight, Lock, Message, Phone, Star, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ fullName: '', phone: '', email: '', password: '', confirmPassword: '', agreed: false })
const rules = {
  fullName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的 11 位手机号', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 8, max: 72, message: '密码长度需为 8-72 位', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/, message: '密码必须同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: (_rule, value, callback) => {
    if (!value) callback(new Error('请再次输入密码'))
    else if (value !== form.password) callback(new Error('两次输入的密码不一致'))
    else callback()
  }, trigger: 'blur' }],
  agreed: [{ validator: (_rule, value, callback) => value ? callback() : callback(new Error('请阅读并同意服务协议')), trigger: 'change' }]
}

async function submit() {
  try {
    await formRef.value.validate()
    loading.value = true
    await auth.register(form)
    ElMessage.success('注册成功，欢迎加入毛球管家')
    router.push(route.query.redirect || '/app/overview')
  } catch (error) {
    if (error?.response) ElMessage.error(error.response.data?.message || '注册失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page register-page">
    <div class="auth-panel register-panel">
      <RouterLink class="brand auth-brand" to="/"><span class="brand-mark"><Star /></span>毛球管家</RouterLink>
      <div class="eyebrow">JOIN THE FAMILY</div>
      <h1>为你和它，<br /><em>建立专属档案。</em></h1>
      <p class="auth-copy">一次注册，即可管理宠物档案、预约护理并保存每次服务记录。</p>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <div class="register-grid">
          <el-form-item label="你的称呼" prop="fullName"><el-input v-model="form.fullName" size="large" maxlength="120" placeholder="例如：周小满" :prefix-icon="User" /></el-form-item>
          <el-form-item label="手机号" prop="phone"><el-input v-model="form.phone" size="large" maxlength="11" inputmode="numeric" placeholder="用于预约联系" :prefix-icon="Phone" /></el-form-item>
        </div>
        <el-form-item label="邮箱" prop="email"><el-input v-model="form.email" size="large" placeholder="用于登录账户" :prefix-icon="Message" /></el-form-item>
        <div class="register-grid">
          <el-form-item label="设置密码" prop="password"><el-input v-model="form.password" size="large" type="password" show-password placeholder="至少 8 位，含字母和数字" :prefix-icon="Lock" /></el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword"><el-input v-model="form.confirmPassword" size="large" type="password" show-password placeholder="再次输入密码" :prefix-icon="Lock" /></el-form-item>
        </div>
        <el-form-item prop="agreed" class="agreement-item"><el-checkbox v-model="form.agreed">我已阅读并同意《服务协议》和《隐私政策》</el-checkbox></el-form-item>
        <el-button native-type="submit" :loading="loading" class="primary-button full-button">创建账号 <ArrowRight /></el-button>
      </el-form>
      <p class="auth-switch">已有账号？<RouterLink :to="{ name: 'login', query: route.query.redirect ? { redirect: route.query.redirect } : {} }">直接登录</RouterLink></p>
    </div>
    <div class="auth-side register-side"><div class="auth-side-caption"><span>会员专属</span><strong>每一次护理，<br />都延续上一次的了解。</strong><p>宠物档案 · 护理记录 · 智能提醒</p></div></div>
  </div>
</template>
