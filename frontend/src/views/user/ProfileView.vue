<script setup>
import { reactive, ref, watch } from 'vue'
import { Check, Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const accountDialog = ref(false)
const profileFormRef = ref()
const form = reactive({
  name: auth.user?.name || '',
  phone: auth.user?.phone || '',
  email: auth.user?.email || '',
  address: auth.user?.address || ''
})
const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const profileRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的 11 位手机号', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ]
}

watch(
  () => auth.user,
  (user) => {
    form.name = user?.name || ''
    form.phone = user?.phone || ''
    form.email = user?.email || ''
    form.address = user?.address || ''
  },
  { deep: true }
)

async function save() {
  try {
    await profileFormRef.value.validate()
    await auth.updateProfile(form)
    ElMessage.success('基本资料已保存到数据库')
  } catch (error) {
    if (error?.response) ElMessage.error(error.response.data?.message || '基本资料保存失败')
  }
}

function openAccountManagement() {
  passwordForm.currentPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  accountDialog.value = true
}

async function changePassword() {
  if (!passwordForm.currentPassword || !passwordForm.newPassword || !passwordForm.confirmPassword) {
    ElMessage.warning('请完整填写密码信息')
    return
  }
  if (passwordForm.newPassword.length < 8) {
    ElMessage.warning('新密码至少需要 8 位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  try {
    await auth.updatePassword(passwordForm)
    accountDialog.value = false
    ElMessage.success('密码已更新')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '密码更新失败')
  }
}
</script>

<template>
  <div class="profile-page">
    <div class="profile-intro">
      <div class="profile-avatar">{{ auth.user?.name?.slice(0, 1) }}</div>
      <div>
        <p class="page-kicker">YOUR PROFILE</p>
        <h2>{{ auth.user?.name }}</h2>
        <span>会员编号 · MC{{ String(auth.user?.id || '').padStart(8, '0') }}</span>
      </div>
    </div>
    <div class="profile-form-wrap">
      <div class="section-title">
        <div>
          <div class="eyebrow">BASIC INFORMATION</div>
          <h2>基本资料</h2>
        </div>
        <el-button class="plain-action" @click="save"><Check /> 保存</el-button>
      </div>
      <el-form ref="profileFormRef" :model="form" :rules="profileRules" label-position="top" class="profile-form">
        <el-form-item label="姓名" prop="name"><el-input v-model="form.name" :prefix-icon="User" /></el-form-item>
        <el-form-item label="手机号" prop="phone"><el-input v-model="form.phone" maxlength="11" inputmode="numeric" /></el-form-item>
        <el-form-item label="邮箱" prop="email"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="常用地址"><el-input v-model="form.address" /></el-form-item>
      </el-form>
      <el-divider />
      <div class="security-row">
        <div>
          <strong><Lock /> 账户安全</strong>
          <span>登录密码、绑定设备与通知设置</span>
        </div>
        <el-button text @click="openAccountManagement">管理 <span>›</span></el-button>
      </div>
    </div>
  </div>

  <el-dialog v-model="accountDialog" title="账号管理" width="460px">
    <el-form label-position="top">
      <el-form-item label="登录账号">
        <el-input :model-value="auth.user?.email || ''" disabled />
      </el-form-item>
      <el-form-item label="当前密码">
        <el-input v-model="passwordForm.currentPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="新密码">
        <el-input v-model="passwordForm.newPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="确认新密码">
        <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="accountDialog = false">取消</el-button>
      <el-button class="primary-button" @click="changePassword">保存密码</el-button>
    </template>
  </el-dialog>
</template>
