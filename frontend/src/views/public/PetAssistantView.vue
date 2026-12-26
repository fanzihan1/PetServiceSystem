<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { usePetsStore } from '../../stores/pets'
import { renderMarkdown } from '../../utils/markdown'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Calendar, ChatDotRound, CopyDocument, Delete, EditPen, Plus, Star, User } from '@element-plus/icons-vue'

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'
const router = useRouter()
const auth = useAuthStore()
const petsStore = usePetsStore()

const input = ref('')
const loading = ref(false)
const abortController = ref(null)
const GREETING = '你好，我是**毛球管家 AI 护理顾问**。\n\n已同步门店实时服务菜单、营业时间以及你的**宠物档案与预约记录**。想了解某次洗护要注意什么、日常喂养常识，或者任何动物问题，直接问我就可以。'
const messages = ref([{ role: 'assistant', content: GREETING, streaming: false }])
const sessions = ref([])
const activeSessionId = ref(null)
const chatBody = ref(null)

const suggestions = computed(() => {
  const firstPet = petsStore.items[0]
  if (firstPet) {
    return [
      `结合${firstPet.name}的档案，这次洗护有什么要注意的？`,
      '帮我看看最近的预约和门店营业时间',
      '有哪些热门护理项目和价格？',
      '猫咪洗澡怎么减少应激？'
    ]
  }
  return [
    '有哪些护理项目和价格？',
    '三家门店地址和营业时间',
    '宠物多久洗一次澡比较合适？',
    '猫咪低应激洗护怎么做？'
  ]
})

const showSuggestions = computed(() => messages.value.length <= 3)

function authHeaders() {
  const token = localStorage.getItem('pet-token')
  return token ? { Authorization: `Bearer ${token}` } : {}
}

function handleAuthError(status) {
  if (status !== 401) return false
  auth.logout()
  router.push({ name: 'login', query: { redirect: '/assistant' } })
  return true
}

function stopStreaming() {
  abortController.value?.abort()
  abortController.value = null
  loading.value = false
  for (const message of messages.value) message.streaming = false
}

async function copyContent(text) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制回答')
  } catch {
    ElMessage.warning('请手动选中文本复制')
  }
}

async function loadSessions() {
  try {
    const response = await fetch(`${API_BASE}/ai/sessions`, { headers: authHeaders() })
    if (handleAuthError(response.status) || !response.ok) return
    const body = await response.json().catch(() => null)
    sessions.value = body?.data || []
  } catch {
    // Non-blocking
  }
}

function newChat() {
  stopStreaming()
  activeSessionId.value = null
  messages.value = [{ role: 'assistant', content: GREETING, streaming: false }]
}

async function selectSession(session) {
  if (session.id === activeSessionId.value) return
  stopStreaming()
  try {
    const response = await fetch(`${API_BASE}/ai/sessions/${session.id}/messages`, { headers: authHeaders() })
    if (handleAuthError(response.status)) return
    if (!response.ok) throw new Error('load failed')
    const body = await response.json().catch(() => null)
    const history = (body?.data || []).map((item) => ({ role: item.role, content: item.content, streaming: false }))
    activeSessionId.value = session.id
    messages.value = history.length ? history : [{ role: 'assistant', content: GREETING, streaming: false }]
    await scrollToBottom()
  } catch {
    ElMessage.error('历史对话读取失败，请重试')
  }
}

async function renameSession(session) {
  try {
    const { value } = await ElMessageBox.prompt('输入新的对话标题', '重命名', {
      inputValue: session.title,
      inputPattern: /\S+/,
      inputErrorMessage: '标题不能为空',
      confirmButtonText: '保存',
      cancelButtonText: '取消'
    })
    const response = await fetch(`${API_BASE}/ai/sessions/${session.id}`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json', ...authHeaders() },
      body: JSON.stringify({ title: value.trim() })
    })
    if (handleAuthError(response.status)) return
    if (!response.ok) throw new Error('rename failed')
    const body = await response.json()
    session.title = body?.data?.title || value.trim()
    ElMessage.success('已更新标题')
  } catch (err) {
    if (err !== 'cancel' && err?.message === 'rename failed') ElMessage.error('重命名失败')
  }
}

async function deleteSession(session) {
  try {
    await ElMessageBox.confirm(`删除「${session.title}」后无法恢复。`, '删除对话', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch { return }
  try {
    const response = await fetch(`${API_BASE}/ai/sessions/${session.id}`, { method: 'DELETE', headers: authHeaders() })
    if (handleAuthError(response.status)) return
    if (!response.ok) throw new Error('delete failed')
    sessions.value = sessions.value.filter((item) => item.id !== session.id)
    if (session.id === activeSessionId.value) newChat()
    ElMessage.success('已删除对话')
  } catch {
    ElMessage.error('删除失败，请重试')
  }
}

async function ensureSession(question) {
  if (activeSessionId.value) return activeSessionId.value
  const response = await fetch(`${API_BASE}/ai/sessions`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...authHeaders() },
    body: JSON.stringify({ title: question.slice(0, 22) })
  })
  if (handleAuthError(response.status)) return null
  if (!response.ok) throw new Error('create failed')
  const body = await response.json().catch(() => null)
  const session = body?.data
  if (!session) throw new Error('create failed')
  sessions.value = [session, ...sessions.value]
  activeSessionId.value = session.id
  return session.id
}

function createTypewriter(message) {
  const state = { queue: [], timer: null, stopped: false, finished: false, resolveDone: null }
  const donePromise = new Promise((resolve) => { state.resolveDone = resolve })
  const pump = () => {
    if (state.stopped) return
    if (state.queue.length === 0) {
      state.timer = null
      if (state.finished) state.resolveDone()
      return
    }
    const batch = Math.max(1, Math.ceil(state.queue.length / 36))
    message.content += state.queue.splice(0, batch).join('')
    void scrollToBottom()
    state.timer = window.setTimeout(pump, 20)
  }
  return {
    get done() { return donePromise },
    enqueue(chunk) {
      if (state.stopped || !chunk) return
      state.queue.push(...Array.from(chunk))
      if (state.timer === null) pump()
    },
    finish() {
      state.finished = true
      if (state.timer === null && state.queue.length === 0) state.resolveDone()
    },
    fail() {
      state.stopped = true
      if (state.timer !== null) { window.clearTimeout(state.timer); state.timer = null }
      state.resolveDone()
    }
  }
}

function decodeSseData(rawPayload) {
  if (!rawPayload) return ''
  if (rawPayload.startsWith('{')) {
    try {
      const parsed = JSON.parse(rawPayload)
      if (typeof parsed.content === 'string') return parsed.content
    } catch { /* fallback */ }
  }
  return rawPayload
}

async function ask(text = input.value) {
  const question = text.trim()
  if (!question || loading.value) return
  let sessionId
  try {
    sessionId = await ensureSession(question)
    if (sessionId === null) return
  } catch { sessionId = null }

  input.value = ''
  messages.value.push({ role: 'user', content: question })
  messages.value.push({ role: 'assistant', content: '', streaming: true })
  const assistantMessage = messages.value[messages.value.length - 1]
  const typewriter = createTypewriter(assistantMessage)
  loading.value = true
  abortController.value = new AbortController()
  await scrollToBottom()

  try {
    const response = await fetch(`${API_BASE}/ai/chat/stream`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', ...authHeaders() },
      signal: abortController.value.signal,
      body: JSON.stringify({
        question,
        sessionId,
        messages: messages.value.slice(0, -2).filter((i) => i.content && !i.streaming).slice(-20).map(({ role, content }) => ({ role, content }))
      })
    })
    if (!response.ok) {
      if (handleAuthError(response.status)) return
      const err = await response.json().catch(() => null)
      throw new Error(err?.message || 'AI 管家暂不可用，请稍后重试')
    }
    if (!response.body) throw new Error('AI 管家暂不可用')

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    const applyEvent = (rawEvent) => {
      const lines = rawEvent.split('\n')
      let eventName = 'message'
      const dataLines = []
      for (const line of lines) {
        if (line.startsWith('event:')) { eventName = line.slice(6).trim(); continue }
        if (line.startsWith('data:')) {
          const rest = line.slice(5)
          dataLines.push(rest.startsWith(' ') ? rest.slice(1) : rest)
        }
      }
      const rawData = dataLines.join('\n')
      if (!rawData) return
      if (eventName === 'error') throw new Error(rawData)
      if (eventName === 'message') typewriter.enqueue(decodeSseData(rawData))
    }

    while (true) {
      const { done, value } = await reader.read()
      buffer += decoder.decode(value || new Uint8Array(), { stream: !done }).replace(/\r\n/g, '\n')
      let boundary = buffer.indexOf('\n\n')
      while (boundary !== -1) {
        const rawEvent = buffer.slice(0, boundary).trim()
        buffer = buffer.slice(boundary + 2)
        if (rawEvent) applyEvent(rawEvent)
        boundary = buffer.indexOf('\n\n')
      }
      if (done) break
    }
    const tail = buffer.trim()
    if (tail) applyEvent(tail)
    typewriter.finish()
    await typewriter.done
  } catch (error) {
    typewriter.fail()
    if (error.name !== 'AbortError') {
      assistantMessage.content = error.message || 'AI 管家暂不可用，请稍后重试'
    } else if (!assistantMessage.content) {
      assistantMessage.content = '（已停止生成）'
    }
  } finally {
    abortController.value = null
    assistantMessage.streaming = false
    loading.value = false
    await scrollToBottom()
    void loadSessions()
  }
}

onMounted(() => {
  loadSessions()
  if (auth.role === 'user') petsStore.load().catch(() => {})
})
onBeforeUnmount(() => abortController.value?.abort())

async function scrollToBottom() {
  await nextTick()
  if (chatBody.value) chatBody.value.scrollTop = chatBody.value.scrollHeight
}
</script>

<template>
  <section class="assistant-page">
    <div class="container assistant-shell">
      <div class="assistant-intro">
        <h1>AI 宠物管家</h1>
        <p>已关联实时门店价目表、营业时段以及你的宠物档案与护理小结，适合咨询洗护建议、日常喂养与排期问题。</p>

        <div v-if="petsStore.items.length" class="assistant-context-card">
          <strong>当前已关联宠物档案</strong>
          <div class="assistant-pet-chips">
            <span v-for="pet in petsStore.items" :key="pet.id" class="assistant-pet-chip">
              {{ pet.name }}（{{ pet.breed || pet.species }}）
            </span>
          </div>
        </div>

        <div class="assistant-scope">
          <span><Star /> 按品种、月龄和洗护习惯给建议</span>
          <span><Calendar /> 可直接查询你的近期预约与门店时间</span>
          <span><ChatDotRound /> 日常喂养、换毛季与行为问题都能聊</span>
        </div>
      </div>

      <div class="assistant-chat">
        <aside class="chat-sidebar">
          <button type="button" class="chat-new" :disabled="loading" @click="newChat">
            <Plus /> 新建对话
          </button>
          <div class="chat-session-list">
            <div
              v-for="session in sessions"
              :key="session.id"
              class="chat-session"
              :class="{ active: session.id === activeSessionId }"
              @click="selectSession(session)"
            >
              <span class="chat-session-title">{{ session.title }}</span>
              <span class="chat-session-actions">
                <button type="button" class="chat-session-btn" title="重命名" @click.stop="renameSession(session)">
                  <EditPen />
                </button>
                <button type="button" class="chat-session-btn danger" title="删除" @click.stop="deleteSession(session)">
                  <Delete />
                </button>
              </span>
            </div>
            <p v-if="!sessions.length" class="chat-session-empty">发送第一条消息后自动保存对话</p>
          </div>
        </aside>

        <div class="chat-main">
          <div ref="chatBody" class="assistant-chat-body">
            <div v-for="(message, index) in messages" :key="index" class="chat-message" :class="message.role">
              <div class="chat-avatar">
                <component :is="message.role === 'assistant' ? ChatDotRound : User" />
              </div>
              <div class="chat-bubble" :class="{ streaming: message.streaming }">
                <template v-if="message.role === 'assistant'">
                  <div class="md-content" v-html="renderMarkdown(message.content)" />
                  <i v-if="message.streaming" class="chat-cursor" aria-hidden="true">▍</i>
                  <div v-if="!message.streaming && message.content && index > 0" class="chat-bubble-tools">
                    <button type="button" class="chat-copy-btn" @click="copyContent(message.content)">
                      <CopyDocument style="width: 12px; vertical-align: -2px;" /> 复制
                    </button>
                  </div>
                </template>
                <template v-else>
                  <span>{{ message.content }}</span>
                </template>
              </div>
            </div>
          </div>

          <div v-if="showSuggestions" class="assistant-suggestions">
            <button v-for="item in suggestions" :key="item" type="button" :disabled="loading" @click="ask(item)">
              {{ item }}
            </button>
          </div>

          <form class="assistant-input" @submit.prevent="ask()">
            <el-input
              v-model="input"
              size="large"
              maxlength="1000"
              placeholder="问点什么，例如洗护注意事项、门店时间或换毛护理"
              :disabled="loading"
            />
            <el-button v-if="loading" type="button" class="stop-button" @click="stopStreaming">
              停止
            </el-button>
            <el-button v-else class="primary-button small-button" native-type="submit" :disabled="!input.trim()">
              发送
            </el-button>
          </form>
        </div>
      </div>
    </div>
  </section>
</template>
