<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue'
import { Plus, X, Check, Users, House, Eye, EyeOff, KeyRound } from 'lucide-vue-next'
import PixelArt from './PixelArt.vue'
import type { World, Account, MemberForm, BuildingForm } from './types'

const props = defineProps<{ world: World; accounts: Account[]; busy: boolean }>()
const emit = defineEmits<{
  close: []
  save: [id: number | null, form: MemberForm]
  rename: [form: BuildingForm]
}>()
const dialog = ref<HTMLElement>()
const returnFocus = document.activeElement as HTMLElement | null
const page = ref<'beds' | 'building'>('beds')
const error = ref('')
const reveal = ref(false)
const editing = ref<number | null>(null)
const current = computed(() => props.accounts.find(a => a.id === editing.value))
const rooms = computed(() => [...props.world.rooms].sort((a, b) => a.index - b.index))
const board = computed(() => rooms.value.map(room => ({
  ...room,
  beds: Array.from({ length: room.capacity }, (_, i) => {
    const slot = i + 1
    const person = props.accounts.find(a => a.roomId === room.id && a.slot === slot)
    const color = props.world.players.find(p => p.id === person?.id)?.color
    return { slot, roomId: room.id, label: room.name, person, color }
  })
})))
type Bed = (typeof board.value)[number]['beds'][number]
const beds = computed(() => board.value.flatMap(room => room.beds))
const vacant = computed(() => beds.value.filter(b => !b.person))
const available = computed(() => beds.value.filter(b => !b.person || b.person.id === editing.value))
const member = ref<MemberForm>({ username: '', nickname: '', roomId: 0, slot: 0, enabled: true })
const destination = computed({
  get: () => member.value.roomId + '-' + member.value.slot,
  set: (key: string) => {
    const bed = available.value.find(b => b.roomId + '-' + b.slot === key)
    if (bed) {
      member.value.roomId = bed.roomId
      member.value.slot = bed.slot
    }
  }
})
const building = ref<BuildingForm>({ name: props.world.name, rooms: rooms.value.map(r => r.name) })
function selectBed(bed?: Bed) {
  reveal.value = false
  error.value = ''
  editing.value = bed?.person?.id ?? null
  member.value = {
    username: bed?.person?.username ?? '',
    nickname: bed?.person?.nickname ?? '',
    roomId: bed?.roomId ?? 0,
    slot: bed?.slot ?? 0,
    enabled: bed?.person?.enabled ?? true,
    password: ''
  }
}
// 停用的账号也保留床位。提交成功后由父组件刷新名单，清空临时密码。
watch(() => props.accounts, () => selectBed(vacant.value[0] ?? beds.value[0]), { immediate: true })
watch(page, () => { error.value = ''; reveal.value = false })
function save() {
  if (props.busy) return
  const form: MemberForm = { ...member.value, nickname: member.value.nickname.trim() }
  if (!/^[a-zA-Z0-9_.-]{2,24}$/.test(form.username)) {
    error.value = '用户名限 2～24 位，可用英文字母、数字、下划线、点和短横线。'
    return
  }
  if (!form.nickname) {
    error.value = '请填写昵称。'
    return
  }
  if (!available.value.some(b => b.roomId === form.roomId && b.slot === form.slot)) {
    error.value = '床位已变动，请重新选择。'
    return
  }
  if (current.value?.admin) {
    form.enabled = true
    delete form.password
  } else if (!current.value || form.password) {
    const password = form.password ?? ''
    if (!password.trim() || password.length < 8 || password.length > 64 ||
        new TextEncoder().encode(password).length > 72) {
      error.value = '密码应为 8～64 个字符，使用中文时总长度不能超过 72 字节。'
      return
    }
  } else {
    delete form.password
  }
  error.value = ''
  emit('save', editing.value, form)
}

function rename() {
  if (props.busy) return
  const name = building.value.name.trim()
  const names = building.value.rooms.map(n => n.trim())
  if (!name || names.some(n => !n)) {
    error.value = '社区名和每间寝室的名字都要填。'
    return
  }
  if (new Set(names).size !== names.length) {
    error.value = '请给每间寝室取不同的名字。'
    return
  }
  error.value = ''
  emit('rename', { name, rooms: names })
}

function close() {
  if (!props.busy) emit('close')
}

function trap(event: KeyboardEvent) {
  const items = dialog.value?.querySelectorAll<HTMLElement>(
    'button:enabled, input:enabled, select:enabled'
  )
  if (!items?.length) return
  const first = items[0], last = items[items.length - 1]
  if (event.shiftKey && document.activeElement === first) {
    event.preventDefault()
    last.focus()
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault()
    first.focus()
  }
}
watch(() => props.busy, busy => {
  if (!busy && !dialog.value?.contains(document.activeElement)) dialog.value?.focus()
}, { flush: 'post' })
onMounted(() => dialog.value?.focus())
onBeforeUnmount(() => returnFocus?.focus())
</script>

<template>
  <div class="housing" @click.self="close" @keydown.esc.stop="close" @keydown.tab="trap">
    <section ref="dialog" class="book" role="dialog" aria-modal="true" aria-labelledby="housing-title"
      :aria-busy="busy" tabindex="-1">
      <header>
        <PixelArt name="crown" width="36" />
        <h2 id="housing-title">楼长办公室</h2>
        <button class="close" title="关闭" aria-label="关闭楼长办公室" :disabled="busy" @click="close">
          <X :size="20" />
        </button>
      </header>
      <nav aria-label="楼长管理">
        <button :aria-pressed="page === 'beds'" @click="page = 'beds'"><Users :size="17" />住户和床位</button>
        <button :aria-pressed="page === 'building'" @click="page = 'building'"><House :size="17" />社区设置</button>
      </nav>
      <div v-if="page === 'beds'" class="spread">
        <section class="roster">
          <div class="subhead">
            <h3>床位表</h3><small>已分配 {{ accounts.length }} / {{ beds.length }}</small>
          </div>
          <section v-for="room in board" :key="room.id" class="room" :class="'room-' + room.index">
            <div class="room-label"><i></i><b>{{ room.name }}</b></div>
            <div class="bed-grid">
              <button v-for="bed in room.beds" :key="bed.slot" :disabled="busy"
                :aria-label="room.name + ' ' + bed.slot + ' 号床 ' + (bed.person?.nickname ?? '空床')"
                :title="bed.person ? bed.person.nickname + ' · ' + bed.person.username : '为此床位开户'"
                :aria-pressed="member.roomId === room.id && member.slot === bed.slot"
                :class="{ vacant: !bed.person, paused: bed.person && !bed.person.enabled }"
                @click="selectBed(bed)">
                <small>{{ bed.slot }}</small>
                <PixelArt v-if="bed.person" name="person" :color="bed.color" width="28" />
                <Plus v-else :size="25" />
                <span>{{ bed.person?.nickname ?? '空床' }}</span>
                <em v-if="bed.person?.admin">楼长</em>
                <em v-else-if="bed.person && !bed.person.enabled">停用</em>
              </button>
            </div>
          </section>
          <small class="hint">{{ vacant.length ? '点空床开户，点头像修改住户资料。' : '床位已满，点头像可以修改住户资料。' }}</small>
        </section>
        <form class="edit" @submit.prevent="save">
          <fieldset :disabled="busy">
            <div class="subhead">
              <h3>{{ current ? '编辑住户' : '开通账号' }}</h3>
              <button v-if="current && vacant.length" type="button" class="new-user" @click="selectBed(vacant[0])">
                <Plus :size="14" />新增
              </button>
            </div>
            <label>用户名
              <input v-model="member.username" name="username" autocomplete="off" :readonly="!!current"
                required maxlength="24" spellcheck="false" placeholder="2～24 位英文、数字或 . _ -" />
            </label>
            <label>昵称
              <input v-model="member.nickname" name="nickname" required maxlength="16" placeholder="游戏里怎么称呼你？" />
            </label>
            <label>所属寝室与床位
              <select v-model="destination" name="bed" required>
                <option v-for="bed in available" :key="bed.roomId + '-' + bed.slot"
                  :value="bed.roomId + '-' + bed.slot">
                  {{ bed.label }} · {{ bed.slot }} 号床{{ bed.person ? '（原床位）' : '' }}
                </option>
              </select>
            </label>
            <template v-if="!current?.admin">
              <label>
                {{ current ? '重置密码' : '初始密码' }}
                <span class="password">
                  <input v-model="member.password" :type="reveal ? 'text' : 'password'" name="password"
                    autocomplete="new-password" :required="!current" maxlength="64"
                    :placeholder="current ? '留空则保留原密码' : '至少 8 个字符'" />
                  <button type="button" :aria-label="reveal ? '隐藏密码' : '显示密码'" @click="reveal = !reveal">
                    <EyeOff v-if="reveal" :size="18" /><Eye v-else :size="18" />
                  </button>
                </span>
              </label>
              <small v-if="!current || member.password" class="tip"><KeyRound :size="14" />首次登录需修改初始密码。</small>
              <label v-if="current" class="check">
                <input type="checkbox" v-model="member.enabled" />允许登录
                <small>停用后保留床位</small>
              </label>
            </template>
            <small v-else class="tip"><KeyRound :size="15" />楼长账号始终启用。</small>
            <p v-if="error" role="alert">{{ error }}</p>
            <button class="primary" type="submit"><Check :size="19" />
              {{ busy ? '正在保存…' : current ? '保存修改' : '开通账号' }}
            </button>
          </fieldset>
        </form>
      </div>
      <form v-else class="building" @submit.prevent="rename">
        <fieldset :disabled="busy">
          <label>社区名称
            <input v-model="building.name" name="community" required maxlength="24" />
          </label>
          <label v-for="(room, i) in rooms" :key="room.id" :class="'room-' + room.index">
            <span class="room-label"><i></i>第 {{ i + 1 }} 间寝室</span>
            <input v-model="building.rooms[i]" :name="'room-' + room.index" required maxlength="12" />
          </label>
          <small>从左到右依次排列。改名后，床位和住户都留在原处。</small>
          <p v-if="error" role="alert">{{ error }}</p>
          <button class="primary" type="submit"><Check :size="19" />{{ busy ? '正在保存…' : '保存名称' }}</button>
        </fieldset>
      </form>
    </section>
  </div>
</template>

<style scoped>
.housing {
  --ink: #443338;
  --sub: #806455;
  --line: #dcc7a8;
  --paper: #fff9e9;
  position: fixed;
  inset: 0;
  z-index: 50;
  display: grid;
  place-items: center;
  padding: 14px;
  color: var(--ink);
  background: #231d395e;
  backdrop-filter: blur(4px);
  font: 14px/1.45 "Microsoft YaHei", system-ui, sans-serif;
}
.housing, .housing * { box-sizing: border-box }
.book {
  width: min(810px, calc(100vw - 32px));
  max-height: calc(100dvh - 36px);
  overflow: auto;
  overscroll-behavior: contain;
  scrollbar-color: #d1ad83 transparent;
  scrollbar-width: thin;
  background: var(--paper);
  border-radius: 18px;
  border: 3px solid var(--ink);
  box-shadow: 0 5px 0 var(--ink), 0 16px 50px #33263633;
  outline: 0;
}
header, nav, button, .subhead, .room-label, .tip, .check { display: flex; align-items: center; gap: 8px }
h2, h3, p, fieldset { padding: 0; margin: 0 }
h2 { font-size: 20px; letter-spacing: 1px }
h3 { font-size: 16px }
header {
  background: #ffda85;
  border-bottom: 2px solid var(--ink);
  padding: 10px 20px;
  position: sticky;
  z-index: 1;
  top: 0;
}
small { color: var(--sub); font-size: 12px; font-weight: 500 }
button {
  background: none;
  font: inherit;
  font-weight: 700;
  border: none;
  padding: 0;
  color: inherit;
  cursor: pointer;
  justify-content: center;
}
button:disabled { opacity: .58; cursor: wait }
button:focus-visible { outline: 3px solid #408875; outline-offset: 2px }
.close { margin-left: auto; border: 2px solid var(--ink); background: #fff5d3; border-radius: 8px; width: 32px; height: 32px }
.close:hover { background: #ffb399 }
nav { padding: 14px 20px 0 }
nav button { border-radius: 9px; color: var(--sub); padding: 7px 14px; border: 2px solid transparent }
nav [aria-pressed=true] { border-color: var(--ink); background: #b7e5c9; color: var(--ink); box-shadow: 0 2px var(--ink) }
.spread { display: grid; grid-template-columns: 1.14fr 1fr; padding: 19px 22px 23px; gap: 24px }
.roster, .edit, fieldset, label { min-width: 0 }
.edit { border-left: 2px dashed var(--line); padding-left: 24px }
.subhead { min-height: 26px; justify-content: space-between }
.room { margin-top: 9px }
.room-label { gap: 7px; font-size: 13px; padding: 0 1px }
.room-0 { --mark: #f4a26a }
.room-1 { --mark: #73d4b9 }
.room-2 { --mark: #b69ae7 }
.room-label i { background: var(--mark); width: 12px; height: 12px; border: 2px solid var(--ink); border-radius: 3px }
.bed-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); margin-top: 5px; gap: 7px }
.bed-grid button {
  flex-direction: column;
  position: relative;
  gap: 1px;
  border-radius: 8px;
  border: 2px solid var(--line);
  background: #fff;
  height: 69px;
  min-width: 0;
  padding: 6px 3px 2px;
  font-size: 12px;
}
.bed-grid small { position: absolute; top: 3px; left: 6px; font-weight: 700; font-size: 11px }
.bed-grid em { position: absolute; right: 1px; top: -3px; padding: 1px 3px; background: #ffdc74; border-radius: 4px; font-size: 10px; font-style: normal; line-height: 1.5 }
.bed-grid span { display: block; width: 100%; white-space: nowrap; text-overflow: ellipsis; overflow: hidden }
.bed-grid .vacant { border-style: dashed; color: var(--sub); background: #fff6df; font-weight: 500 }
.bed-grid .paused { background: #e9e5e2 }
.paused em { background: #edb3a7 }
.bed-grid button:hover { border-color: #906f54 }
.bed-grid [aria-pressed=true] { border: 2px solid var(--ink); color: var(--ink); box-shadow: 0 2px var(--ink); background: #ffe6a6 }
.hint { display: block; margin-top: 14px }
fieldset { border: 0; display: grid; gap: 12px }
label { display: grid; gap: 5px; font-weight: 700; font-size: 13px }
input, select {
  font: 14px/1.4 "Microsoft YaHei", system-ui, sans-serif;
  width: 100%;
  height: 39px;
  border: 2px solid var(--line);
  border-radius: 8px;
  background: white;
  color: var(--ink);
  padding: 0 10px;
}
input:focus, select:focus { border-color: #54947f; outline: none }
input[readonly] { background: #eee8dc; color: #796d67 }
.password { position: relative }
.password input { padding-right: 43px }
.password button { position: absolute; right: 0; width: 40px; top: 0; bottom: 0; color: var(--sub) }
.tip { margin-top: -3px; gap: 5px }
.check { cursor: pointer }
.check input { width: 17px; height: 17px; margin: 0; accent-color: #3d846b }
.check small { margin-left: auto }
.new-user { color: #356b5a; font-size: 13px; gap: 2px; padding: 4px 7px; background: #d7efde; border-radius: 6px }
.primary {
  border: 2px solid var(--ink);
  background: #ffce62;
  padding: 9px;
  border-radius: 9px;
  box-shadow: 0 3px var(--ink);
  margin: 3px 0;
}
.primary:hover { background: #ffda85 }
.primary:active { transform: translateY(2px); box-shadow: 0 1px var(--ink) }
.building { padding: 20px 24px 26px }
.building fieldset { grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px }
.building label:first-child, .building small, .building p, .building button { grid-column: 1 / -1 }
p { color: #9c352c; font-size: 13px }
@media (max-width: 700px) {
  .housing { padding: 9px }
  header { padding: 7px 12px }
  h2 { font-size: 18px }
  nav { padding: 12px 12px 0; gap: 4px }
  nav button { flex: 1; padding: 7px 3px }
  .spread, .building { padding: 14px 13px 17px }
  .spread, .building fieldset { grid-template-columns: minmax(0, 1fr); gap: 14px }
  .edit { border: 0; padding: 12px 0 0; border-top: 2px dashed var(--line) }
  .bed-grid { gap: 5px }
  .bed-grid button { height: 56px }
  .bed-grid small { top: 0; left: 3px }
  .bed-grid em { top: -4px; right: 0 }
  .room { margin-top: 5px }
  input, select { font-size: 16px }
}
</style>
