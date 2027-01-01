<script setup lang="ts">
import { computed, onMounted, ref, watch, nextTick } from 'vue'
import { Send, ArrowLeft } from 'lucide-vue-next'
import type { Action, World } from './types'
import PixelArt from './PixelArt.vue'

const props = defineProps<{ world: World; recipient: number | null; connected: boolean }>()
const emit = defineEmits<{ action: [action: Action] }>()
const channels = [{ id: 'ALL', label: '全楼' }, { id: 'ROOM', label: '寝室' }, { id: 'NOTE', label: '便签' }]
const tab = ref(props.recipient === null ? 'ALL' : 'NOTE')
const to = ref(props.recipient)
const draft = ref('')
const list = ref<HTMLElement>()
const input = ref<HTMLInputElement>()
const others = computed(() => props.world.players.filter(p => p.id !== props.world.me))
const peer = computed(() => others.value.find(p => p.id === to.value))
const group = computed(() => props.world.messages.filter(m => {
  if (m.channel !== tab.value) return false
  if (tab.value !== 'NOTE') return true
  return (m.authorId === props.world.me && m.targetId === to.value) ||
         (m.authorId === to.value && m.targetId === props.world.me)
}))
const time = (at: number) => new Date(at).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
const conversations = computed(() => {
  const notes = props.world.messages.filter(m => m.channel === 'NOTE')
  return others.value.map(p => ({
    player: p, last: [...notes].reverse().find(n => n.targetId === p.id || n.authorId === p.id)
  })).sort((a, b) => (b.last?.at || 0) - (a.last?.at || 0))
})
const placeholder = computed(() => {
  if (!props.connected) return '正在重连…'
  if (tab.value === 'ROOM') return '只有同寝室的室友能看见'
  if (tab.value === 'NOTE') return '给 ' + peer.value?.nickname + ' 留张便签'
  return '跟大家说点什么…'
})

function writeNote(id: number) {
  to.value = id
  draft.value = ''
}
function send() {
  const text = draft.value.trim()
  if (!props.connected || !text) return
  const action: Action = { type: 'CHAT', channel: tab.value, text }
  if (tab.value === 'NOTE') {
    if (!peer.value) return
    action.targetId = peer.value.id
  }
  emit('action', action)
  draft.value = ''
  input.value?.focus()
}
function scrollToLatest() {
  if (list.value) list.value.scrollTop = list.value.scrollHeight
}
function switchChannel(id: string) {
  tab.value = id
  to.value = null
  draft.value = ''
}
onMounted(scrollToLatest)
watch([tab, to], async () => {
  await nextTick()
  scrollToLatest()
  if (window.matchMedia('(pointer:fine)').matches) input.value?.focus()
})
watch(() => group.value.at(-1)?.id, async () => {
  const el = list.value
  if (el && el.scrollHeight - el.clientHeight - el.scrollTop > 96 &&
      group.value.at(-1)?.authorId !== props.world.me) return
  await nextTick()
  scrollToLatest()
})
</script>

<template>
  <div class="xy-chat">
    <div class="xy-tabs">
      <button v-for="c in channels" :key="c.id" :aria-pressed="c.id === tab" @click="switchChannel(c.id)">
        {{ c.label }}
      </button>
    </div>
    <section v-if="tab === 'NOTE' && !peer" class="xy-scroll">
      <p v-if="!others.length" class="xy-empty">等朋友住进来，就可以给他们写便签啦。</p>
      <button v-for="{player, last} in conversations" :key="player.id" class="xy-row" @click="writeNote(player.id)">
        <PixelArt name="person" :color="player.color" class="xy-face" />
        <span class="xy-name">
          <b>{{ player.nickname }}</b>
          <small>{{ last?.text || '写下第一张便签' }}</small>
        </span>
        <small v-if="last">{{ time(last.at) }}</small>
        <PixelArt v-else name="note" width="25" />
      </button>
    </section>
    <template v-else>
      <button v-if="peer" class="xy-note-to" @click="switchChannel('NOTE')">
        <ArrowLeft :size="16" /> {{ peer.nickname }}
      </button>
      <section ref="list" class="xy-scroll xy-messages" role="log">
        <div v-if="!group.length" class="xy-empty">
          <PixelArt :name="peer ? 'note' : 'chat'" width="50" />
          <p>{{ peer ? '给桌上留张便签吧，离线也能收到。' : tab === 'ROOM' ? '只有同寝室的室友能看见。' : '这里是全楼聊天室，来打个招呼吧。' }}</p>
        </div>
        <div v-for="m in group" :key="m.id" class="xy-message" :class="{ 'is-mine': m.authorId === world.me }">
          <small>{{ m.author }} · {{ time(m.at) }}</small>
          <span>{{ m.text }}</span>
        </div>
      </section>
      <form class="xy-send" @submit.prevent="send">
        <input ref="input" v-model="draft" maxlength="160" :placeholder="placeholder" aria-label="消息" :disabled="!connected" />
        <button class="xy-btn xy-primary" aria-label="发送" :disabled="!connected || !draft.trim()">
          <Send :size="18" />
        </button>
      </form>
    </template>
  </div>
</template>

<style scoped>
.xy-chat { display: flex; flex-direction: column; gap: 12px; height: min(430px, 65dvh) }
.xy-note-to { display: flex; align-items: center; gap: 8px; font-weight: 800; text-align: left; word-break: break-all }
.xy-messages { flex: 1; display: flex; flex-direction: column; gap: 12px; padding: 0 4px }
.xy-message { display: flex; flex-direction: column; align-items: flex-start; gap: 4px; overflow-wrap: anywhere }
.xy-message span { max-width: 85%; padding: 8px 12px; border-radius: 3px 12px 12px 12px; background: white; border: 1px solid #e5d5ba; line-height: 1.6 }
.xy-message.is-mine { align-items: flex-end }
.xy-message.is-mine span { border-radius: 12px 3px 12px 12px; background: #c7f0d6; border-color: #97cdb7 }
.xy-empty { color: #92745e; text-align: center; margin: auto; font-size: 14px; line-height: 1.8 }
.xy-send { display: flex; gap: 8px; padding-bottom: 3px }
</style>
