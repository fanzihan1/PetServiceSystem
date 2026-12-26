<script setup>
import { reactive, ref, watch } from 'vue'
import { Check, Location, Lock, Message, Phone, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const accountDialog = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)
const profileFormRef = ref()

const form = reactive({
  name: auth.user?.name || '',
  phone: auth.user?.phone || '',
  email: auth.user?.email || '',
  address: auth.user?.address || ''
})
const passwordForm = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })
const profileRules = {
  name: [{ required: true, message: '请输入称呼', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的 11 位手机号', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ]
}

watch(() => auth.user, (user) => {
  form.name = user?.name || ''
  form.phone = user?.phone || ''
  form.email = user?.email || ''
  form.address = user?.address || ''
}, { deep: true })

async function save() {
  try {
    await profileFormRef.value.validate()
    savingProfile.value = true
    await auth.updateProfile(form)
    ElMessage.success('个人资料已保存')
  } catch (error) {
    if (error?.response) ElMessage.error(error.response.data?.message || '保存失败')
  } finally { savingProfile.value = false }
}

function openAccountManagement() {
  passwordForm.currentPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  accountDialog.value = true
}

async function changePassword() {
  if (!passwordForm.currentPassword || !passwordForm.newPassword || !passwordForm.confirmPassword) {
    ElMessage.warning('请完整填写密码项')
    return
  }
  if (passwordForm.newPassword.length < 8 || passwordForm.newPassword.length > 72) {
    ElMessage.warning('新密码长度需为 8-72 位')
    return
  }
  if (!/^(?=.*[A-Za-z])(?=.*\d).+$/.test(passwordForm.newPassword)) {
    ElMessage.warning('新密码需同时包含字母和数字')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  savingPassword.value = true
  try {
    await auth.updatePassword(passwordForm)
    accountDialog.value = false
    ElMessage.success('密码已更新')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '密码更新失败')
  } finally { savingPassword.value = false }
}
</script>

<template>
  <div class="profile-page">
    <div class="profile-intro">
      <div class="profile-avatar">{{ auth.user?.name?.slice(0, 1) || '宠' }}</div>
      <div>
        <h2>{{ auth.user?.name }}</h2>
        <span>会员编号 MC{{ String(auth.user?.id || '').padStart(8, '0') }}，可用邮箱或手机号登录</span>
      </div>
    </div>

    <div class="profile-form-wrap">
      <div class="section-title">
        <h2>联系资料</h2>
        <el-button class="primary-button small-button" :loading="savingProfile" @click="save">
          <Check /> 保存更改
        </el-button>
      </div>

      <el-form ref="profileFormRef" :model="form" :rules="profileRules" label-position="top" class="profile-form">
        <el-form-item label="您的称呼" prop="name">
          <el-input v-model="form.name" maxlength="120" :prefix-icon="User" />
        </el-form-item>
        <el-form-item label="手机号码" prop="phone">
          <el-input v-model="form.phone" maxlength="11" inputmode="numeric" :prefix-icon="Phone" />
        </el-form-item>
        <el-form-item label="电子邮箱" prop="email">
          <el-input v-model="form.email" maxlength="255" :prefix-icon="Message" />
        </el-form-item>
        <el-form-item label="常用地址">
          <el-input v-model="form.address" maxlength="255" placeholder="选填，便于就近推荐门店" :prefix-icon="Location" />
        </el-form-item>
      </el-form>

      <el-divider />

      <div class="security-row">
        <div>
          <strong><Lock /> 登录密码</strong>
          <span>密码需为 8 至 72 位字母与数字组合</span>
        </div>
        <el-button class="secondary-button small-button" @click="openAccountManagement">
          修改密码
        </el-button>
      </div>
    </div>

    <el-dialog v-model="accountDialog" title="修改登录密码" width="460px">
      <el-form label-position="top">
        <el-form-item label="登录账号">
          <el-input :model-value="`${auth.user?.email || ''} / ${auth.user?.phone || ''}`" disabled />
        </el-form-item>
        <el-form-item label="当前密码">
          <el-input v-model="passwordForm.currentPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="8-72 位，含字母和数字" />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="accountDialog = false">取消</el-button>
        <el-button class="primary-button small-button" :loading="savingPassword" @click="changePassword">保存新密码</el-button>
      </template>
    </el-dialog>
  </div>
</template>
