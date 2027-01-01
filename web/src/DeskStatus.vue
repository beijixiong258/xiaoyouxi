<script setup lang="ts">
import { computed, ref } from 'vue'
import { AlarmClock, Check, Coffee, Monitor, TimerOff } from 'lucide-vue-next'
import type { Action, DeskActivity, Player } from './types'
import { remaining, statusName } from './activity'

const props = defineProps<{ player: Player; now: number; busy: boolean; connected: boolean }>()
const emit = defineEmits<{ save: [action: Action]; close: [] }>()
const current = computed(() => props.player.activity)
const kind = ref<DeskActivity['kind']>(current.value?.kind ?? 'WORK')
const text = ref(current.value?.text ?? '')
const minutes = ref<number | ''>(current.value
  ? Math.max(1, Math.ceil((current.value.endsAt - props.now) / 60000)) : 30)
const length = computed(() => [...text.value.trim()].length)
const validDuration = computed(() => typeof minutes.value === 'number' &&
  Number.isInteger(minutes.value) && minutes.value >= 1 && minutes.value <= 480)
const canSubmit = computed(() => length.value > 0 && length.value <= 30 && validDuration.value &&
  props.connected && !props.busy && props.player.pose === 'SIT')
function submit() {
  if (!canSubmit.value || typeof minutes.value !== 'number') return
  emit('save', { type: 'ACTIVITY', kind: kind.value, text: text.value.trim(), minutes: minutes.value })
}
</script>

<template>
  <form class="xy-stack xy-scroll desk-form" @submit.prevent="submit">
    <div v-if="current" class="xy-active-card" :class="{ casual: current.kind === 'LEISURE' }">
      <strong>{{ statusName(current) }} · 还剩 {{ remaining(current, now) }}</strong>
      <span>{{ current.text }}</span>
    </div>
    <div class="kinds" role="group" aria-label="事项类型">
      <button type="button" :aria-pressed="kind === 'WORK'" @click="kind = 'WORK'"><Monitor />工作</button>
      <button type="button" :aria-pressed="kind === 'LEISURE'" @click="kind = 'LEISURE'"><Coffee />休闲</button>
    </div>
    <label for="desk-text">正在干什么？<small :class="{ invalid: length > 30 }">{{ length }} / 30</small></label>
    <input id="desk-text" v-model="text" name="activity" autocomplete="off" maxlength="60"
      :placeholder="kind === 'WORK' ? '比如，写论文，先别摇我' : '比如，看电影，欢迎来坐坐'" />
    <label for="desk-duration"><AlarmClock :size="17" />持续多久
      <small v-if="!validDuration" class="invalid">输入 1～480 的整数</small>
    </label>
    <div class="duration">
      <button v-for="n in [15, 30, 60]" :key="n" type="button" :aria-pressed="minutes === n"
        @click="minutes = n">{{ n }} 分</button>
      <span><input id="desk-duration" v-model.number="minutes" type="number" min="1" max="480"
        required step="1" inputmode="numeric" name="minutes" aria-label="自定义时长（分钟）" />分钟</span>
    </div>
    <small class="hint">全楼可见。到点或离座后自动结束。{{ current ? '更新会重新计时。' : '只想坐坐也可以不填。' }}</small>
    <div class="xy-group">
      <button v-if="current" type="button" class="xy-btn" :disabled="!connected || busy"
        @click="emit('save', { type: 'END_ACTIVITY' })"><TimerOff />提前结束</button>
      <button v-else type="button" class="xy-btn" @click="emit('close')">只坐着</button>
      <button class="xy-btn xy-primary" type="submit" :disabled="!canSubmit">
        <Check />{{ current ? '更新状态' : '开始计时' }}
      </button>
    </div>
  </form>
</template>

<style scoped>
.xy-game .desk-form { gap: 10px }
.desk-form label { display: flex; align-items: center; gap: 6px; font-weight: 700; margin-top: 4px }
.desk-form label small { margin-left: auto }
.xy-game .desk-form .invalid { color: #ad3824 }
.kinds, .duration { display: flex; gap: 7px; font-size: 13px }
.xy-game .kinds button, .xy-game .duration button {
  display: flex; align-items: center; justify-content: center; font-weight: 700;
  border: 1.5px solid #ba9973; background: #fffdf1; border-radius: 9px;
  box-shadow: 0 2px #e7c599; flex: 1; height: 36px; white-space: nowrap;
}
.xy-game .kinds button { height: 44px; gap: 9px; font-size: 15px }
.kinds svg { width: 20px; height: 20px }
.xy-game .kinds button[aria-pressed=true], .xy-game .duration button[aria-pressed=true] {
  background: #ffe7a6; border-color: #774b2b; box-shadow: 0 2px #774b2b;
}
.xy-game .kinds button:first-child[aria-pressed=true] { background: #c5e6fa; border-color: #395772; box-shadow: 0 2px #395772 }
.xy-game .kinds button:last-child[aria-pressed=true] { background: #bde8cf; border-color: #39584b; box-shadow: 0 2px #39584b }
.duration span { display: flex; align-items: center; gap: 6px }
.xy-game .duration input { padding: 6px 2px 6px 5px; flex: none; width: 60px; height: 37px; text-align: center }
.xy-game .duration input:focus { outline-offset: 0 }
.xy-game .desk-form .xy-btn { padding-inline: 6px; gap: 5px }
.hint { line-height: 1.65; margin: 4px 0 }
@media (max-width: 365px) { .duration { gap: 4px; font-size: 12px } }
</style>
