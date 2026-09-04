<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Edit, SwitchButton, User } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const props = defineProps({
  subtitle: { type: String, default: '' },
  avatarClass: { type: String, default: '' },
  profilePath: { type: String, default: '' }
})

const auth = useAuthStore()
const router = useRouter()
const menuOpen = ref(false)
const infoDialog = ref(false)

const initial = computed(() => auth.user?.name?.slice(0, 1) || '客')
const roleLabel = computed(() => (auth.role === 'admin' ? '门店管理员' : '宠物家长'))
const memberNo = computed(() => `MC${String(auth.user?.id || '').padStart(8, '0')}`)

function toggleMenu() {
  menuOpen.value = !menuOpen.value
}

function closeMenu() {
  menuOpen.value = false
}

function openInfo() {
  closeMenu()
  infoDialog.value = true
}

function editProfile() {
  infoDialog.value = false
  if (props.profilePath) router.push(props.profilePath)
}

function handleEsc(event) {
  if (event.key === 'Escape') closeMenu()
}
/* PLACEHOLDER_SCRIPT */
</script>
