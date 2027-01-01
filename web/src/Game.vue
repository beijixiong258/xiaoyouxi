<script setup lang="ts">
import { computed, ref, onBeforeUnmount, onMounted, watch } from 'vue'
import {
  RotateCcw, RotateCw, Scan, Plus, Minus, Users, LogOut, Settings, ChevronRight,
  X, Moon, CloudRain, Cat, Megaphone, UserRound, Check, Camera, Sun, WifiOff,
  Armchair, MapPin, Clock3, NotebookPen, Coffee, ArrowLeft, KeyRound
} from 'lucide-vue-next'
import type { Action, Room, World } from './types'
import WorldView from './scene/WorldView.vue'
import GameSky from './GameSky.vue'
import PixelArt from './PixelArt.vue'
import GameChat from './GameChat.vue'
import DeskStatus from './DeskStatus.vue'
import { remaining, statusName } from './activity'
import './game.css'

const props = defineProps<{ world: World; connected: boolean }>()
const gameTitle = document.title
const emit = defineEmits<{ action: [payload: Action, done?: (ok: boolean) => void]; admin: []; logout: []; password: [] }>()
type Panel = 'desk' | 'chat' | 'people' | 'person' | 'news' | 'god'
const titles: Record<Panel, string> = {
  desk: '工位状态', chat: '聊天室', people: '楼层住户', person: '住户名片', news: '楼层日报', god: '上帝模式'
}
const activities = [
  { type: 'SIT', label: '坐下', icon: 'desk' },
  { type: 'SLEEP', label: '睡觉', icon: 'bed' },
  { type: 'ROAM', label: '闲逛', icon: 'roam' },
  { type: 'WAVE', label: '挥手', icon: 'wave' }
]
const poses: Record<string, string> = {
  IDLE: '在楼里', SIT: '在工位', SLEEP: '休息中', VISIT: '在串门', WAVE: '打招呼',
  ROAM: '闲逛中', TAKE: '正在占座', MOVE: '走动中'
}
const paints = ['#ed7857','#ffb52c','#6ab77c','#32aaa8','#5694e8','#9678e5','#e778aa','#5f5a66']
const view = ref<InstanceType<typeof WorldView>>()
const panel = ref<Panel | null>(null)
const selected = ref<number | null>(null)
const recipient = ref<number | null>(null)
const notice = ref('')
const cameraOpen = ref(false)
const focused = ref(-1)
const time = ref(new Date())
const now = ref(props.world.serverTime)
let offset = props.world.serverTime - Date.now()
watch(() => props.world.serverTime, value => {
  offset = value - Date.now()
  now.value = value
})
const savingDesk = ref(false)
const dismissed = ref('')
let timer: number | undefined
const me = computed(() => props.world.players.find(p => p.id === props.world.me))
const person = computed(() => props.world.players.find(p => p.id === selected.value))
const online = computed(() => props.world.players.filter(p => p.online).length)
const members = (room: Room) => props.world.players.filter(p => p.roomId === room.id).sort((a, b) => a.slot - b.slot)
const roomName = (roomId: number) => props.world.rooms.find(r => r.id === roomId)?.name || ''
const clock = computed(() => time.value.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }))
const lastMessage = computed(() => props.world.messages.at(-1))
const recent = computed(() => {
  const last = lastMessage.value
  if (!last) return '去跟大家打个招呼吧'
  if (last.channel === 'NOTE') return last.authorId === props.world.me ? '已送出便签' : last.author + ' 留了一张便签'
  return last.author + '  ' + last.text
})
const unread = ref(0)
const stateTip = ref('')
const pendingNotice = ref<string | null>(null)
let clearTip: number | undefined

watch(() => lastMessage.value?.id, id => {
  if (id && panel.value !== 'chat' && lastMessage.value?.authorId !== props.world.me) unread.value++
})
watch(() => props.world.notice, updated => {
  dismissed.value = ''
  if (pendingNotice.value === updated) {
    pendingNotice.value = null
    showNoticeResult(updated)
  }
})
watch(() => props.world.admin, isAdmin => { if (!isAdmin && panel.value === 'god') panel.value = null })
watch(() => person.value?.id, id => { if (!id && panel.value === 'person') panel.value = 'people' })

function send(action: Action) {
  if (props.connected) emit('action', action)
}
function takeSeat() {
  if (!props.connected || savingDesk.value) return
  savingDesk.value = true
  emit('action', { type: 'SIT' }, ok => {
    savingDesk.value = false
    if (ok) panel.value = 'desk'
  })
}
function setStatus(action: Action) {
  if (!props.connected || savingDesk.value) return
  savingDesk.value = true
  emit('action', action, ok => {
    savingDesk.value = false
    if (ok && panel.value === 'desk') panel.value = null
  })
}
function move(x: number, z: number) {
  send({ type: 'MOVE', x, z })
}
function toggle(name: Panel) {
  panel.value = panel.value === name ? null : name
  if (name === 'chat') {
    recipient.value = null
    unread.value = 0
  }
  if (name === 'god') notice.value = props.world.notice
}
function selectPlayer(id: number) {
  selected.value = id
  panel.value = 'person'
}
function visit(type: 'TAKE' | 'VISIT') {
  if (!person.value) return
  send({ type, targetId: person.value.id })
  panel.value = null
}
function note(id: number) {
  recipient.value = id
  unread.value = 0
  panel.value = 'chat'
}
function reset() {
  view.value?.reset()
  focused.value = -1
}
function focus(idx: number) {
  if (idx < 0) return reset()
  focused.value = idx
  view.value?.focusRoom(idx)
}
function publish(text: string) {
  if (text.trim() !== props.world.notice) {
    pendingNotice.value = text.trim()
    send({ type: 'NOTICE', text: text.trim() })
  } else showNoticeResult(text)
}
function showNoticeResult(text: string) {
  notice.value = text.trim()
  dismissed.value = ''
  stateTip.value = text.trim() ? '已发送广播' : '已撤下广播'
  window.clearTimeout(clearTip)
  clearTip = window.setTimeout(() => { stateTip.value = '' }, 2400)
}
function openAdmin() {
  panel.value = null
  emit('admin')
}
function closeOnEscape(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    panel.value = null
    cameraOpen.value = false
  }
}
onMounted(() => {
  timer = window.setInterval(() => {
    time.value = new Date()
    now.value = Date.now() + offset
  }, 1000)
  window.addEventListener('keydown', closeOnEscape)
})
onBeforeUnmount(() => {
  window.clearInterval(timer)
  window.clearTimeout(clearTip)
  window.removeEventListener('keydown', closeOnEscape)
})
</script>

<template>
  <main class="xy-game" :class="{ 'xy-night': world.night }">
    <GameSky :night="world.night" :rain="world.rain" />
    <WorldView ref="view" :world="world" :now="now" @move="move" @player="selectPlayer" @focus="focused = $event" />
    <header class="xy-header">
      <button class="xy-brand xy-panel" title="查看楼层日报" @click="toggle('news')">
        <PixelArt name="house" class="xy-brand-mark" />
        <span>
          <b>{{ gameTitle }}</b>
          <small v-if="world.name && world.name !== gameTitle">{{ world.name }}</small>
        </span>
      </button>
      <nav class="xy-rooms xy-panel" aria-label="切换镜头">
        <button :aria-pressed="focused === -1" title="重置为楼层全景" @click="reset">
          全景
        </button>
        <button v-for="r in world.rooms" :key="r.id" :aria-pressed="focused === r.index"
          :title="r.name + ' · 已入住 ' + members(r).length + '/' + r.capacity" @click="focus(r.index)">
          <i class="xy-room-dot" :class="'room-'+r.index"></i>
          <span>{{ r.name }}</span>
        </button>
      </nav>
      <div class="xy-header-tools">
        <button class="xy-panel xy-online" title="楼层住户" @click="toggle('people')">
          <i class="xy-dot" :class="{live: connected}"></i>{{ online }} 人在线
        </button>
        <button v-if="world.admin" class="xy-btn xy-king" title="上帝模式" aria-label="上帝模式" @click="toggle('god')">
          <PixelArt name="crown" width="28" />
        </button>
        <button class="xy-btn xy-avatar" aria-label="我的名片" title="我的名片" @click="selectPlayer(world.me)">
          <PixelArt name="person" :color="me?.color" width="32" />
        </button>
      </div>
    </header>

    <div class="xy-notices">
      <div v-if="!connected" class="xy-notice xy-panel" role="status">
        <WifiOff :size="18" /> 正在重连，稍等一下…
      </div>
      <div v-if="world.notice && dismissed !== world.notice" class="xy-notice xy-panel" role="status">
        <Megaphone :size="18" /> <span>{{ world.notice }}</span>
        <button class="xy-icon" aria-label="收起广播" @click="dismissed = world.notice"><X :size="16" /></button>
      </div>
    </div>

    <aside class="xy-camera" :class="{ open: cameraOpen }" aria-label="控制镜头">
      <div class="xy-panel xy-camera-list">
        <button class="xy-icon" aria-label="向左旋转" title="左转 15°" @click="view?.rotate(-15)"><RotateCcw /></button>
        <button class="xy-icon" aria-label="向右旋转" title="右转 15°" @click="view?.rotate(15)"><RotateCw /></button>
        <hr/>
        <button class="xy-icon" aria-label="放大" title="放大" @click="view?.zoom(1.18)"><Plus /></button>
        <button class="xy-icon" aria-label="缩小" title="缩小" @click="view?.zoom(1/1.18)"><Minus /></button>
        <hr/>
        <button class="xy-icon" aria-label="重置视角" title="重置视角" @click="reset"><Scan /></button>
      </div>
      <button class="xy-btn xy-camera-toggle" aria-label="镜头控制" :aria-expanded="cameraOpen" @click="cameraOpen = !cameraOpen">
        <Camera :size="20" />
      </button>
    </aside>

    <footer class="xy-footer">
      <button class="xy-chat-preview xy-panel" title="聊天室和便签" aria-label="聊天室和便签" @click="toggle('chat')">
        <span class="xy-chat-icon">
          <PixelArt name="chat" width="32" />
          <i v-if="unread">{{ unread > 9 ? '9+' : unread }}</i>
        </span>
        <span class="xy-name"><b>聊天与便签</b><small>{{ recent }}</small></span>
      </button>
      <nav class="xy-dock xy-panel" aria-label="人物动作">
        <button v-for="a in activities" :key="a.type" :aria-pressed="me?.pose === a.type"
          :disabled="!connected || savingDesk" :title="a.type === 'SIT' ? '回到工位，设置或结束当前状态' : a.label"
          @click="a.type === 'SIT' ? takeSeat() : send({ type: a.type })">
          <PixelArt :name="a.icon" />{{ a.label }}
        </button>
      </nav>
      <button class="xy-panel xy-time" title="查看楼层日报" @click="toggle('news')">
        <CloudRain v-if="world.rain" color="#497b9b" fill="#aedae7" />
        <Moon v-else-if="world.night" color="#78689c" fill="#d7bbee" />
        <Sun v-else color="#dc8a30" fill="#ffce5f" />
        <span>{{ clock }}</span>
        <PixelArt name="news" width="28" />
      </button>
    </footer>

    <template v-if="panel">
      <div class="xy-scrim" @click="panel = null"></div>
      <aside class="xy-window xy-panel" :class="{ 'on-left': panel === 'chat' }" role="dialog" :aria-label="titles[panel]">
        <header>
          <button v-if="panel === 'person'" class="xy-icon" title="楼层住户" aria-label="返回住户列表" @click="panel = 'people'">
            <ArrowLeft :size="18" />
          </button>
          <PixelArt v-else :name="({ desk: 'desk', chat: 'chat', people: 'person', news: 'news', god: 'crown' })[panel]" width="27" />
          <strong>{{ titles[panel] }}</strong>
          <button class="xy-icon" title="关闭" aria-label="关闭" @click="panel = null"><X :size="19" /></button>
        </header>
        <DeskStatus v-if="panel === 'desk' && me" :player="me" :now="now" :busy="savingDesk" :connected="connected"
          @close="panel = null" @save="setStatus" />
        <GameChat v-if="panel === 'chat'" :world="world" :recipient="recipient" :connected="connected" @action="send" />

        <div v-if="panel === 'people'" class="xy-scroll">
          <section v-for="room in world.rooms" :key="room.id" class="xy-roster">
            <h3>
              <i class="xy-room-dot" :class="'room-'+room.index"></i>{{ room.name }}
              <small>{{ members(room).length }} / {{ room.capacity }} 人</small>
            </h3>
            <button v-for="player in members(room)" :key="player.id" class="xy-row" @click="selectPlayer(player.id)">
              <PixelArt class="xy-face" name="person" :color="player.color" />
              <span class="xy-name">
                <b>{{ player.nickname }}{{ player.id === world.me ? '（我）' : '' }}</b>
                <small v-if="player.activity">{{ statusName(player.activity) }} · {{ player.activity.text }} · {{ remaining(player.activity, now) }}</small>
                <small v-else>{{ player.slot }} 号床 · {{ player.online ? poses[player.pose] || '在线' : '离线' }}</small>
              </span>
              <i class="xy-dot" :class="{live: player.online}"></i>
              <ChevronRight :size="16" />
            </button>
            <p v-if="!members(room).length" class="xy-muted">还没有人入住</p>
          </section>
        </div>

        <div v-if="panel === 'person' && person" class="xy-stack xy-scroll">
          <div class="xy-profile">
            <PixelArt class="xy-face" name="person" :color="person.color" />
            <div>
              <b>{{ person.nickname }}</b>
              <small><i class="xy-dot" :class="{live: person.online}"></i>{{ person.online ? poses[person.pose] || '在线' : '离线' }}</small>
              <small><MapPin :size="14" />{{ roomName(person.roomId) }} · {{ person.slot }} 号床</small>
            </div>
          </div>
          <div v-if="person.activity" class="xy-active-card" :class="{ casual: person.activity.kind === 'LEISURE' }">
            <strong>{{ statusName(person.activity) }} · 还剩 {{ remaining(person.activity, now) }}</strong>
            <span>{{ person.activity.text }}</span>
          </div>
          <template v-if="person.id === world.me">
            <button v-if="person.pose === 'SIT' || person.activity" class="xy-btn xy-primary" :disabled="!connected || savingDesk"
              @click="takeSeat"><Clock3 />{{ person.activity ? '管理工位状态' : '设置工位状态' }}</button>
            <h3>换件衣服</h3>
            <div class="xy-swatches">
              <button v-for="paint in paints" :key="paint" :style="{ backgroundColor: paint }"
                :title="paint" :aria-label="'切换衣服颜色 '+paint" :disabled="!connected"
                @click="send({type:'COLOR', color: paint})">
                <Check v-if="person.color.toLowerCase() === paint" :size="17" color="white" />
              </button>
            </div>
            <button class="xy-btn" @click="panel = 'people'"><Users />楼层住户</button>
            <button v-if="world.admin" class="xy-btn" @click="openAdmin"><Settings />管理后台</button>
            <button class="xy-btn" @click="panel = null; emit('password')"><KeyRound />修改密码</button>
            <button class="xy-btn" @click="emit('logout')"><LogOut />退出登录</button>
          </template>
          <template v-else>
            <button class="xy-btn xy-primary" :disabled="!connected" @click="visit('VISIT')"><Coffee />去陪 TA</button>
            <button class="xy-btn" :disabled="!connected" @click="visit('TAKE')"><Armchair />占 TA 的座</button>
            <button class="xy-btn" @click="note(person.id)"><NotebookPen />写张便签</button>
          </template>
        </div>

        <div v-if="panel === 'news'" class="xy-stack xy-scroll">
          <h3><Clock3 :size="17" />{{ time.toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' }) }}</h3>
          <article>{{ world.digest || '楼里静悄悄的，等朋友们回来吧。' }}</article>
          <article v-if="world.notice"><b>楼内广播</b><p>{{ world.notice }}</p></article>
          <button class="xy-btn" @click="panel = 'people'"><UserRound />看看谁在楼里</button>
        </div>

        <div v-if="panel === 'god' && world.admin" class="xy-stack xy-scroll">
          <button class="xy-toggle" :aria-pressed="world.night" :disabled="!connected" @click="send({type:'NIGHT'})">
            <Moon />全楼熄灯<i></i>
          </button>
          <button class="xy-toggle" :aria-pressed="world.rain" :disabled="!connected" @click="send({type:'RAIN'})">
            <CloudRain />窗外下雨<i></i>
          </button>
          <button class="xy-toggle" :aria-pressed="world.cats" :disabled="!connected" @click="send({type:'CATS'})">
            <Cat />召唤猫咪<i></i>
          </button>
          <form class="xy-stack" @submit.prevent="publish(notice)">
            <h3><Megaphone :size="17" />全楼广播</h3>
            <input v-model="notice" maxlength="80" placeholder="写点什么，所有人都能看见" aria-label="全楼广播内容" />
            <div class="xy-group">
              <button class="xy-btn xy-primary" :disabled="!connected || !notice.trim()">发布广播</button>
              <button type="button" class="xy-btn" :disabled="!connected || !world.notice" @click="publish('')">撤下</button>
            </div>
          </form>
          <small v-if="stateTip" role="status">{{ stateTip }}</small>
          <button class="xy-btn" @click="openAdmin"><Settings />管理后台</button>
        </div>
      </aside>
    </template>
  </main>
</template>
