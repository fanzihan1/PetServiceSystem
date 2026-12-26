<script setup>
import { onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
import BrandMark from '../../components/BrandMark.vue'

const formRef = ref()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const rules = {
  username: [{ required: true, message: '请输入邮箱或 11 位手机号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

onMounted(() => {
  if (route.query.expired) {
    ElMessage.warning('登录已过期，请重新登录')
  }
})

async function submit() {
  try {
    await formRef.value.validate()
    loading.value = true
    await auth.login(form)
    ElMessage.success(`欢迎回来，${auth.user?.name || ''}`)
    router.push(route.query.redirect || (auth.role === 'admin' ? '/admin/dashboard' : '/app/overview'))
  } catch (error) {
    if (error?.response) {
      ElMessage.error(error.response.data?.message || '登录失败，请核对账号与密码')
    }
  } finally {
    loading.value = false
  }
}

function fillDemo(username, password) {
  form.username = username
  form.password = password
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-panel">
      <RouterLink class="brand auth-brand" to="/">
        <BrandMark :size="34" />
        <span class="brand-name">毛球管家</span>
      </RouterLink>
      <h1>欢迎回来</h1>
      <p class="auth-copy">使用邮箱或手机号登录，查看预约排期、宠物档案与美容师护理小结。</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <el-form-item label="邮箱或手机号" prop="username">
          <el-input v-model="form.username" size="large" placeholder="name@example.com 或 11 位手机号" :prefix-icon="User" />
        </el-form-item>
        <el-form-item label="登录密码" prop="password">
          <el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入密码" :prefix-icon="Lock" />
        </el-form-item>
        <el-button native-type="submit" :loading="loading" class="primary-button full-button" style="margin-top: 8px;">
          登录
        </el-button>
      </el-form>

      <p class="auth-switch">
        还没有账号？
        <RouterLink :to="{ name: 'register', query: route.query.redirect ? { redirect: route.query.redirect } : {} }">
          注册家长账号
        </RouterLink>
      </p>

      <div class="demo-hint">
        <span>体验演示账号，点击直接填充</span>
        <div class="demo-cards">
          <button type="button" class="demo-card-btn" @click="fillDemo('user@petservice.local', 'User123!')">
            <strong>家长端（周小满）</strong>
            <small>含豆豆、年糕档案与预约</small>
          </button>
          <button type="button" class="demo-card-btn" @click="fillDemo('admin@petservice.local', 'Admin123!')">
            <strong>店长后台（林店长）</strong>
            <small>经营统计、排班与门店</small>
          </button>
        </div>
      </div>
    </div>

    <div class="auth-side" aria-hidden="true">
      <img class="auth-side-photo" src="/images/login-dog.jpg" alt="" />
      <div class="auth-side-note">
        <strong>让每次见面都比上一次更懂它</strong>
        <p>实时记录怕风力道、耳道敏感点与最爱的冻干口味。</p>
      </div>
    </div>
  </div>
</template>
