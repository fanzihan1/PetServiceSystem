<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { ElMessageBox } from 'element-plus'
import { ChatDotRound, Delete, Plus, Promotion, Star, User } from '@element-plus/icons-vue'

const router = useRouter()
const auth = useAuthStore()
const input = ref('')
const loading = ref(false)
const abortController = ref(null)
const GREETING = '你好，我是毛球管家的 AI 助手。什么问题都可以问我；动物、宠物护理和毛球管家项目相关的问题我尤其擅长。'
const messages = ref([{ role: 'assistant', content: GREETING, streaming: false }])
const sessions = ref([])
const activeSessionId = ref(null)
const chatBody = ref(null)
const suggestions = [
  '宠物一周洗几次澡最合适？',
  '鱼的记忆有几秒钟？',
  '毛球管家有哪些服务？',
  '门店几点营业？',
  '狗狗洗澡后一直挠怎么办？'
]

function authHeaders() {
  const token = localStorage.getItem('pet-token')
  return token ? { Authorization: `Bearer ${token}` } : {}
}

function handleAuthError(status) {
  if (status !== 401 && status !== 403) return false
  auth.logout()
  router.push({ name: 'login', query: { redirect: '/assistant' } })
  return true
}

function stopStreaming() {
  abortController.value?.abort()
  abortController.value = null
  loading.value = false
  for (const message of messages.value) {
    message.streaming = false
  }
}

async function loadSessions() {
  try {
    const response = await fetch('/api/ai/sessions', { headers: authHeaders() })
    if (handleAuthError(response.status)) return
    if (!response.ok) return
    const body = await response.json().catch(() => null)
    sessions.value = body?.data || []
  } catch {
    // 会话列表加载失败不影响提问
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
    const response = await fetch(`/api/ai/sessions/${session.id}/messages`, { headers: authHeaders() })
    if (handleAuthError(response.status)) return
    if (!response.ok) throw new Error('加载会话失败')
    const body = await response.json().catch(() => null)
    const history = (body?.data || []).map((item) => ({ role: item.role, content: item.content, streaming: false }))
    activeSessionId.value = session.id
    messages.value = history.length
      ? history
      : [{ role: 'assistant', content: GREETING, streaming: false }]
    await scrollToBottom()
  } catch {
    // 加载失败保持当前会话不变
  }
}

async function deleteSession(session) {
  try {
    await ElMessageBox.confirm(`删除会话「${session.title}」？`, '删除会话', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    const response = await fetch(`/api/ai/sessions/${session.id}`, {
      method: 'DELETE',
      headers: authHeaders()
    })
    if (handleAuthError(response.status)) return
    if (!response.ok) return
    sessions.value = sessions.value.filter((item) => item.id !== session.id)
    if (session.id === activeSessionId.value) {
      newChat()
    }
  } catch {
    // 删除失败保持现状
  }
}

async function ensureSession(question) {
  if (activeSessionId.value) return activeSessionId.value
  const response = await fetch('/api/ai/sessions', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...authHeaders() },
    body: JSON.stringify({ title: question.slice(0, 20) })
  })
  if (handleAuthError(response.status)) return null
  if (!response.ok) throw new Error('创建会话失败')
  const body = await response.json().catch(() => null)
  const session = body?.data
  if (!session) throw new Error('创建会话失败')
  sessions.value = [session, ...sessions.value]
  activeSessionId.value = session.id
  return session.id
}

function createTypewriter(message) {
  const state = {
    queue: [],
    timer: null,
    stopped: false,
    finished: false,
    resolveDone: null
  }
  const donePromise = new Promise((resolve) => {
    state.resolveDone = resolve
  })

  const pump = () => {
    if (state.stopped) return
    if (state.queue.length === 0) {
      state.timer = null
      if (state.finished) state.resolveDone()
      return
    }
    // 积压越多每次吐得越快，避免流已结束打字机还拖很久
    const batch = Math.max(1, Math.ceil(state.queue.length / 40))
    message.content += state.queue.splice(0, batch).join('')
    void scrollToBottom()
    state.timer = window.setTimeout(pump, 24)
  }

  return {
    get done() { return donePromise },
    enqueue(chunk) {
      if (state.stopped) return
      state.queue.push(...Array.from(chunk))
      if (state.timer === null) {
        pump()
      }
    },
    finish() {
      state.finished = true
      if (state.timer === null && state.queue.length === 0) {
        state.resolveDone()
      }
    },
    fail() {
      state.stopped = true
      if (state.timer !== null) {
        window.clearTimeout(state.timer)
        state.timer = null
      }
      state.resolveDone()
    }
  }
}

async function ask(text = input.value) {
  const question = text.trim()
  if (!question || loading.value) return

  let sessionId
  try {
    sessionId = await ensureSession(question)
    if (sessionId === null) return // 登录失效，已跳转登录页
  } catch {
    sessionId = null // 会话创建失败也不阻塞提问，只是不保存历史
  }

  input.value = ''
  messages.value.push({ role: 'user', content: question })
  messages.value.push({ role: 'assistant', content: '', streaming: true })
  // 必须取数组里的响应式代理，直接改原始对象不会触发视图更新，
  // 否则打字机写了半天页面不渲染，最后一次性全部显示
  const assistantMessage = messages.value[messages.value.length - 1]
  const typewriter = createTypewriter(assistantMessage)
  loading.value = true
  abortController.value = new AbortController()
  await scrollToBottom()

  try {
    const response = await fetch('/api/ai/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders()
      },
      signal: abortController.value.signal,
      body: JSON.stringify({
        question,
        sessionId,
        messages: messages.value
          .slice(0, -2)
          .filter((item) => item.content && !item.streaming)
          .slice(-20)
          .map(({ role, content }) => ({ role, content }))
      })
    })

    if (!response.ok) {
      if (handleAuthError(response.status)) return
      const error = await response.json().catch(() => null)
      throw new Error(error?.message || 'AI 服务暂时不可用，请稍后再试。')
    }

    if (!response.body) {
      throw new Error('AI 服务暂时不可用，请稍后再试。')
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    const applyEvent = (rawEvent) => {
      const lines = rawEvent.split(/\r?\n/)
      let eventName = 'message'
      const dataLines = []
      for (const line of lines) {
        if (line.startsWith('event:')) {
          eventName = line.slice(6).trim()
          continue
        }
        if (line.startsWith('data:')) {
          dataLines.push(line.slice(5).trimStart())
        }
      }
      const data = dataLines.join('\n')
      if (!data) return
      if (eventName === 'error') {
        throw new Error(data)
      }
      if (eventName === 'message') {
        typewriter.enqueue(data)
        return
      }
      if (eventName === 'done') {
        return
      }
    }

    while (true) {
      const { done, value } = await reader.read()
      buffer += decoder.decode(value || new Uint8Array(), { stream: !done })
      let boundary = buffer.indexOf('\n\n')
      while (boundary !== -1) {
        const rawEvent = buffer.slice(0, boundary).trim()
        buffer = buffer.slice(boundary + 2)
        if (rawEvent) {
          applyEvent(rawEvent)
        }
        boundary = buffer.indexOf('\n\n')
      }
      if (done) break
    }
    const tail = buffer.trim()
    if (tail) {
      applyEvent(tail)
    }
    typewriter.finish()
    await typewriter.done
  } catch (error) {
    typewriter.fail()
    if (error.name !== 'AbortError') {
      assistantMessage.content = error.message || 'AI 服务暂时不可用，请稍后再试。'
    }
  } finally {
    abortController.value = null
    assistantMessage.streaming = false
    loading.value = false
    await scrollToBottom()
    void loadSessions()
  }
}

onMounted(loadSessions)

onBeforeUnmount(() => {
  abortController.value?.abort()
})

async function scrollToBottom() {
  await nextTick()
  if (chatBody.value) {
    chatBody.value.scrollTop = chatBody.value.scrollHeight
  }
}
</script>

<template>
  <section class="assistant-page">
    <div class="container assistant-shell">
      <div class="assistant-intro">
        <div class="eyebrow accent-eyebrow">AI ASSISTANT</div>
        <h1>问动物，问毛球管家，什么都可以问。</h1>
        <p>它可以回答任何问题；涉及动物、护理和毛球管家项目时，会结合项目知识给出更准确的回答。</p>
        <div class="assistant-scope">
          <span><Star /> 宠物护理</span>
          <span><ChatDotRound /> 动物知识</span>
          <span><Promotion /> 项目咨询</span>
        </div>
      </div>

      <div class="assistant-chat">
        <aside class="chat-sidebar">
          <button type="button" class="chat-new" :disabled="loading" @click="newChat">
            <Plus /> 新会话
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
              <button
                type="button"
                class="chat-session-delete"
                title="删除会话"
                @click.stop="deleteSession(session)"
              >
                <Delete />
              </button>
            </div>
            <p v-if="!sessions.length" class="chat-session-empty">暂无历史会话</p>
          </div>
        </aside>

        <div class="chat-main">
          <div ref="chatBody" class="assistant-chat-body">
            <div
              v-for="(message, index) in messages"
              :key="index"
              class="chat-message"
              :class="message.role"
            >
              <div class="chat-avatar">
                <component :is="message.role === 'assistant' ? ChatDotRound : User" />
              </div>
              <div class="chat-bubble" :class="{ streaming: message.streaming }">
                <span>{{ message.content }}</span>
                <i v-if="message.streaming" class="chat-cursor" aria-hidden="true">▍</i>
              </div>
            </div>
          </div>

          <div class="assistant-suggestions">
            <button
              v-for="item in suggestions"
              :key="item"
              type="button"
              :disabled="loading"
              @click="ask(item)"
            >
              {{ item }}
            </button>
          </div>

          <form class="assistant-input" @submit.prevent="ask()">
            <el-input
              v-model="input"
              size="large"
              maxlength="800"
              show-word-limit
              placeholder="输入任何问题，动物、宠物护理或毛球管家相关都可以"
            />
            <el-button class="primary-button" native-type="submit" :loading="loading">
              发送 <Promotion />
            </el-button>
          </form>
        </div>
      </div>
    </div>
  </section>
</template>
