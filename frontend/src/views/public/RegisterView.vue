<script setup>
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Lock, Message, Phone, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
import BrandMark from '../../components/BrandMark.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const legalDialog = ref(false)
const legalType = ref('terms')

const form = reactive({
  fullName: '',
  phone: '',
  email: '',
  password: '',
  confirmPassword: '',
  agreed: false
})

const rules = {
  fullName: [{ required: true, message: '请输入您的称呼', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的 11 位手机号', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请设置登录密码', trigger: 'blur' },
    { min: 8, max: 72, message: '密码长度需为 8-72 位', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/, message: '密码需同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [
    {
      validator: (_rule, value, callback) => {
        if (!value) callback(new Error('请再次输入密码'))
        else if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  agreed: [
    {
      validator: (_rule, value, callback) => (value ? callback() : callback(new Error('请先阅读并同意服务协议与隐私政策'))),
      trigger: 'change'
    }
  ]
}

function openLegal(type) {
  legalType.value = type
  legalDialog.value = true
}

async function submit() {
  try {
    await formRef.value.validate()
    loading.value = true
    await auth.register(form)
    ElMessage.success('账号已创建，欢迎来到毛球管家')
    router.push(route.query.redirect || '/app/overview')
  } catch (error) {
    if (error?.response) {
      ElMessage.error(error.response.data?.message || '注册失败，请稍后重试')
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-panel register-panel">
      <RouterLink class="brand auth-brand" to="/">
        <BrandMark :size="34" />
        <span class="brand-name">毛球管家</span>
      </RouterLink>
      <h1>创建家长账号</h1>
      <p class="auth-copy">注册后即可为毛孩子建档、实时选时段预约并留存护理小结。</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <div class="register-grid">
          <el-form-item label="您的称呼" prop="fullName">
            <el-input v-model="form.fullName" size="large" maxlength="120" placeholder="例如：周小满" :prefix-icon="User" />
          </el-form-item>
          <el-form-item label="手机号码" prop="phone">
            <el-input v-model="form.phone" size="large" maxlength="11" inputmode="numeric" placeholder="可用于直接登录" :prefix-icon="Phone" />
          </el-form-item>
        </div>

        <el-form-item label="电子邮箱" prop="email">
          <el-input v-model="form.email" size="large" placeholder="name@example.com" :prefix-icon="Message" />
        </el-form-item>

        <div class="register-grid">
          <el-form-item label="设置密码" prop="password">
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="8-72 位，含字母与数字" :prefix-icon="Lock" />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" size="large" type="password" show-password placeholder="再次输入密码" :prefix-icon="Lock" />
          </el-form-item>
        </div>

        <el-form-item prop="agreed">
          <el-checkbox v-model="form.agreed">
            我已阅读并同意
            <span class="agreement-link" @click.stop.prevent="openLegal('terms')">《用户服务协议》</span>
            和
            <span class="agreement-link" @click.stop.prevent="openLegal('privacy')">《隐私保护政策》</span>
          </el-checkbox>
        </el-form-item>

        <el-button native-type="submit" :loading="loading" class="primary-button full-button">
          创建账号
        </el-button>
      </el-form>

      <p class="auth-switch">
        已有账号？
        <RouterLink :to="{ name: 'login', query: route.query.redirect ? { redirect: route.query.redirect } : {} }">
          返回登录
        </RouterLink>
      </p>
    </div>

    <div class="auth-side" aria-hidden="true">
      <img class="auth-side-photo" src="/images/login-dog.jpg" alt="" />
      <div class="auth-side-note">
        <strong>一宠一档，从第一次洗护开始</strong>
        <p>多只宠物档案、实时余位预约与 AI 养护顾问随时同步。</p>
      </div>
    </div>

    <el-dialog
      v-model="legalDialog"
      :title="legalType === 'terms' ? '毛球管家用户服务协议' : '毛球管家隐私保护政策'"
      width="500px"
    >
      <div style="color: var(--ink-soft); line-height: 1.85; font-size: 14px;">
        <template v-if="legalType === 'terms'">
          <p>1. <strong>预约与改期</strong>：可实时查询门店工位并自助改期或取消，释放后的时段将立即开放给其他家长。</p>
          <p>2. <strong>健康告知</strong>：请在宠物档案中如实填写过敏史、疫苗情况及怕风、胆小等护理注意事项。</p>
          <p>3. <strong>透明定价</strong>：所有服务明码标价，未经家长确认不会产生额外收费。</p>
        </template>
        <template v-else>
          <p>1. <strong>信息最小化</strong>：仅收集完成预约所需的称呼、手机、邮箱与爱宠护理档案。</p>
          <p>2. <strong>密码加密</strong>：密码通过 BCrypt 不可逆哈希存储。</p>
          <p>3. <strong>AI 对话隐私</strong>：仅在您本人登录会话下关联宠物习惯以生成护理建议，不对外共享联系方式。</p>
        </template>
      </div>
      <template #footer>
        <el-button class="primary-button small-button" @click="form.agreed = true; legalDialog = false">
          我已知晓并同意
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>
