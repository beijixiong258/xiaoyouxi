<script setup lang="ts">
import { defineAsyncComponent, onBeforeUnmount, onMounted, ref, shallowRef } from 'vue'
import type { Account, Action, BuildingForm, MemberForm, UserSession, World } from './types'
import { request, RequestError } from './api'
import Login from './Login.vue'
import PasswordForm from './PasswordForm.vue'

const Game = defineAsyncComponent(() => import('./Game.vue'))
const AdminPanel = defineAsyncComponent(() => import('./AdminPanel.vue'))
const session = ref<UserSession>({ name: '', authenticated: false, csrf: '', mustChange: false })
const world = shallowRef<World>()
const accounts = ref<Account[]>([])
const adminOpen = ref(false)
const passwordOpen = ref(false)
const busy = ref(false)
const connected = ref(false)
const loginError = ref('')
const message = ref('')
let socket: WebSocket | undefined
let retry = 0
let reconnectTimer = 0
let messageTimer = 0
let generation = 0

function toast(text: string) {
  message.value = text
  clearTimeout(messageTimer)
  messageTimer = window.setTimeout(() => { message.value = '' }, 3400)
}

function disconnect() {
  generation++
  window.clearTimeout(reconnectTimer)
  const previous = socket
  socket = undefined
  connected.value = false
  previous?.close()
}

function signedOut() {
  disconnect()
  session.value.authenticated = false
  session.value.mustChange = false
  world.value = undefined
  accounts.value = []
  passwordOpen.value = false
  adminOpen.value = false
}

function failure(error: unknown) {
  if (error instanceof RequestError && error.status === 401) {
    signedOut()
    loginError.value = error.message
    return
  }
  const msg = error instanceof RequestError ? error.message : '暂时连不上宿舍，请稍后重试'
  if (session.value.authenticated) toast(msg)
  else loginError.value = msg
}

// 同一个连接只允许一次快照请求在途。期间收到的推送合并成下一次读取。
function connect() {
  disconnect()
  const epoch = generation
  const ws = new WebSocket((location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/ws')
  socket = ws
  let fetching = false
  let dirty = false
  async function sync() {
    if (epoch !== generation) return
    dirty = true
    if (fetching) return
    fetching = true
    try {
      while (dirty && generation === epoch) {
        dirty = false
        const next = await request<World>('/world')
        if (epoch !== generation || ws.readyState !== WebSocket.OPEN) return
        world.value = next
        session.value.name = next.name
        connected.value = true
        retry = 0
      }
    } catch (err) {
      if (epoch !== generation) return
      failure(err)
      ws.close()
    } finally {
      fetching = false
    }
  }
  // 服务端连接成功后会立即推送。网络中间层丢掉首次通知时也主动拉取一次。
  ws.onopen = () => window.setTimeout(() => {
    if (epoch === generation && !connected.value && !fetching) void sync()
  }, 1200)
  ws.onmessage = () => void sync()
  ws.onclose = () => {
    if (generation !== epoch) return
    connected.value = false
    reconnectTimer = window.setTimeout(async () => {
      if (epoch !== generation) return
      try {
        const fresh = await request<UserSession>('/session')
        if (epoch !== generation) return
        if (!fresh.authenticated || fresh.mustChange) {
          signedOut()
          loginError.value = '登录状态已变更，请重新登录'
          return
        }
        session.value = fresh
      } catch (err) {
        if (epoch !== generation) return
        if (err instanceof RequestError && err.status === 401) return failure(err)
      }
      if (epoch === generation) connect()
    }, Math.min(15000, 800 * 2 ** retry++))
  }
}

async function loadSession() {
  const fresh = await request<UserSession>('/session')
  session.value = fresh
  if (fresh.authenticated && !fresh.mustChange) connect()
}

async function login(username: string, password: string) {
  busy.value = true
  loginError.value = ''
  try {
    const fresh = await request<UserSession>('/session')
    await request('/login', 'POST', fresh.csrf, new URLSearchParams({ username, password }))
    await loadSession()
  } catch (err) {
    if (err instanceof RequestError && err.status === 401) loginError.value = '用户名或密码不正确，或账号已停用'
    else failure(err)
  } finally {
    busy.value = false
  }
}

async function logout() {
  try {
    await request('/logout', 'POST', session.value.csrf)
    signedOut()
    loginError.value = ''
  } catch (err) { failure(err) }
}

async function changePassword(oldPassword: string, password: string) {
  busy.value = true
  try {
    await request('/password', 'POST', session.value.csrf, { oldPassword, password })
    signedOut()
    toast('密码已更新，请用新密码登录')
  } catch (err) { failure(err) }
  finally { busy.value = false }
}

async function act(payload: Action, done?: (ok: boolean) => void) {
  try {
    await request('/actions', 'POST', session.value.csrf, payload)
    done?.(true)
  } catch (err) {
    done?.(false)
    failure(err)
  }
}

async function manage(operation?: () => Promise<void>) {
  if (busy.value) return
  busy.value = true
  const epoch = generation
  try {
    await operation?.()
    const list = await request<Account[]>('/admin/members')
    if (generation !== epoch) return
    accounts.value = list
    adminOpen.value = true
    if (operation) toast('已保存')
  } catch (err) { failure(err) }
  finally { busy.value = false }
}
function save(id: number | null, form: MemberForm) {
  const path = id === null ? '/admin/members' : '/admin/members/' + id
  void manage(() => request(path, id === null ? 'POST' : 'PUT', session.value.csrf, form))
}
function rename(form: BuildingForm) {
  void manage(() => request('/admin/building', 'PUT', session.value.csrf, form))
}

onMounted(async () => {
  busy.value = true
  try { await loadSession() }
  catch (err) { failure(err) }
  finally { busy.value = false }
})
onBeforeUnmount(() => { disconnect(); clearTimeout(messageTimer) })
</script>

<template>
  <Login v-if="!session.authenticated" :name="session.name" :busy="busy" :error="loginError" @login="login" />
  <Game v-else-if="world" :world="world" :connected="connected" @action="act" @admin="manage()"
    @logout="logout" @password="passwordOpen = true" />
  <div v-else-if="!session.mustChange" class="waiting" role="status">
    <img src="/dorm.svg" width="48" alt="" />
    <p>正在回寝室…</p>
    <button type="button" @click="logout">返回登录</button>
  </div>
  <AdminPanel v-if="world && adminOpen" :world="world" :accounts="accounts" :busy="busy"
    @save="save" @rename="rename" @close="adminOpen = false" />
  <PasswordForm v-if="session.mustChange || passwordOpen" :first="session.mustChange" :busy="busy"
    @submit="changePassword" @cancel="session.mustChange ? logout() : passwordOpen = false" />
  <div v-if="message" class="xy-flash" role="status">{{ message }}</div>
</template>

<style>
body { margin: 0; color: #453546; background: #232643; font-family: "Microsoft YaHei", "PingFang SC", sans-serif; }
input, textarea, select, button { font: inherit; }
button { cursor: pointer; }
button:disabled { cursor: default; }
.waiting { height: 100dvh; display: grid; place-content: center; justify-items: center; color: #fff0cf; }
.waiting button { color: inherit; border: none; background: none; text-decoration: underline; }
.xy-flash { position: fixed; top: 10%; left: 50%; transform: translateX(-50%); z-index: 1000; padding: 12px 20px;
  border: 2px solid #332a36; border-radius: 12px; box-shadow: 0 4px #332a36; background: #fff2d4;
  max-width: 85vw; width: max-content; pointer-events: none; box-sizing: border-box; font-weight: 700; }
</style>
