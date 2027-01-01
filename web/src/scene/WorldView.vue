<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import type { World, Player } from '../types'
import { createCat, createStudent, type Actor } from './actors'
import { makeDiorama, palettes } from './diorama'
import { Monitor, Coffee } from 'lucide-vue-next'
import { remaining, statusName } from '../activity'

const props = defineProps<{ world: World; now: number }>()
const emit = defineEmits<{ move: [x: number, z: number]; player: [id: number]; focus: [index: number] }>()
const container = ref<HTMLElement>()
const fallback = ref(false)
const camera = new THREE.OrthographicCamera(-20, 20, 12, -12, .1, 230)
const scene = new THREE.Scene()
const ray = new THREE.Raycaster()
const plane = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0)
const shadowGeometry = new THREE.CircleGeometry(.44, 16)
const shadowMaterial = new THREE.MeshBasicMaterial({ color: 0x4b2136, transparent: true, opacity: .24, depthWrite: false })
const DEG = Math.PI / 180
const TILT = 43 * DEG
const defaults = { yaw: 16 * DEG, scale: 1, x: 18, z: 6, room: -1 }
const view = { ...defaults }
const clamp = THREE.MathUtils.clamp
let width = 1, height = 1, units = 1
let renderer: THREE.WebGLRenderer | undefined
let building: ReturnType<typeof makeDiorama> | undefined
let observer: ResizeObserver | undefined
let frame = 0, prev = 0
let active = true
let lastFrame = 0
const tagElements = new Map<string, HTMLElement>()
const messageBy = ref<Record<number, string>>({})
const point = new THREE.Vector3()

function tag(key: string, el: unknown) {
  if (el instanceof HTMLElement) tagElements.set(key, el)
  else tagElements.delete(key)
}

function save() {
  try {
    localStorage.setItem('xiaoyouxi.camera.' + props.world.me, JSON.stringify(view))
  } catch { /* Using the game in a private window still works. */ }
}

function restore() {
  try {
    const saved = JSON.parse(localStorage.getItem('xiaoyouxi.camera.' + props.world.me) || 'null')
    if (saved && [saved.yaw, saved.scale, saved.x, saved.z].every(Number.isFinite)) {
      view.yaw = saved.yaw % (2 * Math.PI)
      view.x = clamp(saved.x, 0, 36)
      view.z = clamp(saved.z, 0, 12)
      view.scale = clamp(saved.scale, .6, 5)
      const centered = props.world.rooms.find(r => view.x === 6 + r.index * 12 && view.scale > 1.3)
      view.room = [0, 1, 2, -1].includes(saved.room) ? saved.room : centered?.index ?? -1
      emit('focus', view.room)
      return
    }
  } catch { /* Fall back to the initial view. */ }
  if (width < 680 && width < height) {
    const me = props.world.players.find(p => p.id === props.world.me)
    const home = props.world.rooms.find(room => room.id === me?.roomId)
    view.room = home?.index ?? 1
    view.x = view.room * 12 + 6
    emit('focus', view.room)
    view.scale = 2.3
  }
}

function updateCamera() {
  const ax = Math.sin(view.yaw), az = Math.cos(view.yaw)
  const tilt = TILT
  const target = point.set(view.x, 1.22, view.z)
  camera.position.set(ax * Math.cos(tilt), Math.sin(tilt), az * Math.cos(tilt))
    .multiplyScalar(85).add(target)
  camera.lookAt(target)
  const narrow = width < 720
  const gutter = narrow ? 24 : 148
  const top = Math.min(height * .23, narrow ? 122 : 98)
  const bottom = Math.min(height * .23, narrow ? 122 : 111)
  const landscape = Math.abs(az) * 36.7 + Math.abs(ax) * 13
  const depth = Math.abs(az) * 13 + Math.abs(ax) * 36.7
  const portrait = depth * Math.sin(tilt) + 6.2 * Math.cos(tilt)
  units = Math.max(landscape / Math.max(width - gutter, width * .65), portrait / (height - top - bottom)) / view.scale
  camera.left = -width * units / 2
  camera.right = width * units / 2
  camera.top = (height + top - bottom) * units / 2
  camera.bottom = camera.top - height * units
  camera.updateProjectionMatrix()
  camera.updateMatrixWorld()
  building?.angle(view.yaw)
}

function rotate(deg: number) {
  view.yaw = (view.yaw + deg * DEG) % (2 * Math.PI)
  updateCamera()
  save()
}
function zoom(factor: number) {
  view.scale = clamp(view.scale * factor, .6, 5)
  updateCamera()
  save()
}
function reset() {
  Object.assign(view, defaults)
  updateCamera()
  save()
}
function focusRoom(idx: number) {
  view.room = clamp(idx, 0, 2)
  view.x = 6 + 12 * view.room
  view.z = 5
  view.scale = 1
  updateCamera()
  const ax = Math.abs(Math.sin(view.yaw)), az = Math.abs(Math.cos(view.yaw))
  const roomWidth = (ax + az) * 12.6
  const roomHeight = roomWidth * Math.sin(TILT) + 5 * Math.cos(TILT)
  const narrow = width < 720
  const safeWidth = Math.max(width * .67, width - (narrow ? 16 : 148))
  const safeHeight = Math.max(height * .58, height - (narrow ? 224 : 190))
  zoom(Math.max(1.02, units * Math.min(safeWidth / roomWidth, safeHeight / roomHeight)))
}
defineExpose({ rotate, zoom, reset, focusRoom })

const bedHeight = 2.51
type Waypoint = { x: number; z: number; y?: number }
interface Character {
  actor: Actor
  shadow: THREE.Mesh
  route: Waypoint[]
  player: Player
}
const students = new Map<number, Character>()
const cats: { actor: Actor; shadow: THREE.Mesh }[] = []

function placeActor(actor: Actor) {
  const shadow = new THREE.Mesh(shadowGeometry, shadowMaterial)
  shadow.rotation.x = -Math.PI / 2
  scene.add(actor.root, shadow)
  return { actor, shadow }
}

function dropActor({ actor, shadow }: { actor: Actor; shadow: THREE.Mesh }) {
  actor.dispose()
  shadow.removeFromParent()
}

// 床头朝外墙。上下床时都先经过靠中央过道的梯子。
function ladder(bed: Waypoint) {
  return { x: bed.x + (bed.x % 12 < 6 ? 1.34 : -1.34), z: bed.z + 1.23 }
}

function route(position: THREE.Vector3, player: Player) {
  // 爬梯中途改主意时，沿当前位置下梯，避免再从半空绕回床面。
  const onLadder = position.y > .25 && position.y < bedHeight - .01
  const from = position.y > .25 && !onLadder ? ladder(position) : position
  const to = player.pose === 'SLEEP' ? ladder(player) : player
  const home = (x: number) => Math.min(2, Math.floor(x / 12)) * 12 + 6
  const initial = home(from.x), final = home(to.x)
  const points: Waypoint[] = []
  if (position.y > .25) {
    if (!onLadder) points.push({ ...from, y: bedHeight })
    points.push({ x: from.x, z: from.z, y: 0 })
  }
  if (from.z < 9 && (initial !== final || to.z >= 9)) {
    points.push({ x: initial, z: from.z }, { x: initial, z: 10.58 })
  }
  if (to.z < 9 && (initial !== final || from.z >= 9)) {
    points.push({ x: final, z: 10.58 }, { x: final, z: to.z })
  } else if (from.z < 9 && to.z < 9 && Math.abs(from.z - to.z) > .55 &&
      (Math.abs(initial - from.x) > 2.35 || Math.abs(final - to.x) > 2.35)) {
    points.push({ x: initial, z: from.z }, { x: final, z: to.z })
  }
  points.push({ x: to.x, z: to.z })
  if (player.pose === 'SLEEP') {
    points.push({ ...to, y: bedHeight }, { x: player.x, z: player.z, y: bedHeight })
  }
  return points
}

function synchronize() {
  if (!renderer) return
  const { players, night } = props.world
  building?.lighting(night)
  for (const [id, character] of students) {
    if (!players.some(p => p.id === id)) {
      dropActor(character)
      students.delete(id)
    }
  }
  for (const player of players) {
    let entry = students.get(player.id)
    if (!entry) {
      entry = { ...placeActor(createStudent(player.id, player.color)), player: { ...player }, route: [] }
      entry.actor.root.position.set(player.x, player.pose === 'SLEEP' ? bedHeight : 0, player.z)
      students.set(player.id, entry)
    } else if (entry.player.color !== player.color) {
      const actor = createStudent(player.id, player.color)
      actor.root.position.copy(entry.actor.root.position)
      actor.root.quaternion.copy(entry.actor.root.quaternion)
      entry.actor.dispose()
      entry.actor = actor
      scene.add(actor.root)
    }
    if (player.x !== entry.player.x || player.z !== entry.player.z) {
      entry.route = route(entry.actor.root.position, player)
      if (!player.online || document.hidden) {
        entry.route = []
        entry.actor.root.position.set(player.x, player.pose === 'SLEEP' ? bedHeight : 0, player.z)
      }
    }
    entry.player = { ...player }
  }
  const desired = props.world.cats ? 6 : 1
  while (cats.length < desired) cats.push(placeActor(createCat(cats.length)))
  while (cats.length > desired) dropActor(cats.pop()!)
}

// Reserve screen space for the current player before fitting neighbouring labels.
type Label = { el: HTMLElement; x: number; y: number; w: number; h: number; priority: number }
const labels: Label[] = []
function placeLabels() {
  const visible: Label[] = []
  labels.sort((a, b) => b.priority - a.priority || a.y - b.y)
  for (const item of labels) {
    const { el, x, y, h, w, priority } = item
    const steps = priority ? [0, -1, 1, -2, 2] : [0, -1, 1]
    let found = false
    for (const step of steps) {
      const dx = Math.sign(step) * Math.round(Math.min(w * .41, 33))
      const px = x + dx
      const py = y - Math.max(0, Math.abs(step) - 1) * (h + 4)
      if (visible.some(t => Math.abs(t.x - px) < (w + t.w) / 2 + 3 && py > t.y - t.h - 4 && py - h < t.y + 4)) continue
      visible.push({ ...item, x: px, y: py })
      el.style.transform = 'translate3d(' + px + 'px,' + py + 'px,0) translate(-50%,-100%)'
      el.style.zIndex = String(Math.max(1, py + 20))
      found = true
      break
    }
    el.style.visibility = found ? '' : 'hidden'
  }
  labels.length = 0
}

function pin(key: string, x: number, y: number, z: number, player?: Player) {
  const el = tagElements.get(key)
  if (!el) return
  point.set(x, y, z).project(camera)
  const px = Math.round((point.x + 1) * width / 2)
  const py = Math.round((1 - point.y) * height / 2)
  labels.push({
    el, x: px, y: py - (player ? 4 : 0), w: el.offsetWidth, h: el.offsetHeight,
    priority: !player ? 4 : player.id === props.world.me ? 3 : player.activity ? 2 : player.online ? 1 : 0,
  })
}

function tickCharacter(c: Character, secs: number, dt: number) {
  const { player, route, actor, shadow } = c
  const pos = actor.root.position
  if (route.length) {
    const { x, z, y = .008 } = route[0]
    const dx = x - pos.x, dz = z - pos.z, dy = y - pos.y
    const distance = Math.hypot(dx, dz, dy)
    const step = dt * (Math.abs(dy) > .1 || y > 1 ? 3.6 : route.length > 1 ? 8.8 : 5.2)
    if (distance <= step) {
      pos.set(x, y, z)
      route.shift()
    } else {
      pos.x += dx * step / distance
      pos.z += dz * step / distance
      pos.y += dy * step / distance
      actor.root.rotation.y = Math.abs(dy) > .1 ? Math.PI : Math.atan2(dx, dz)
    }
  }
  const pose = route.length ? 'WALK' : player.pose
  const atChair = (pos.z === 3.12 || pos.z === 7.31) && (pos.x % 12 === 2.25 || pos.x % 12 === 9.75)
  const sit = pose === 'SIT' || pose === 'TAKE' || (pose === 'WAVE' && atChair)
  const sleep = pose === 'SLEEP' || (pose === 'WAVE' && pos.y === bedHeight)
  const rug = Math.abs(pos.x % 12 - 6) < 1.85 && Math.abs(pos.z - 4.63) < 2.4
  if (!route.length) {
    pos.y = sleep ? bedHeight : rug ? .075 : .008
    actor.root.rotation.y = sit ? Math.PI : sleep ? (pos.x % 12 < 6 ? Math.PI / 2 : -Math.PI / 2) : view.yaw
  }
  shadow.visible = pos.y < .2 && !sit
  shadow.position.set(pos.x, pos.y + .025, pos.z)
  let animation = pose
  if (sleep) animation = 'SLEEP'
  else if (sit && pose === 'WAVE') animation = 'SIT_WAVE'
  else if (pose === 'SIT' && player.activity) animation = player.activity.kind
  else if (route.length && pos.y > .12 && pos.y < bedHeight - .01) animation = 'CLIMB'
  actor.update(animation, secs)
  const offset = sleep ? (pos.x % 12 < 6 ? -.52 : .52) : 0
  const rise = sleep ? 1.15 : sit ? 2.94 : 2.26
  pin('p' + player.id, pos.x + offset, pos.y + rise, pos.z, player)
}

function animate(timestamp: number) {
  frame = requestAnimationFrame(animate)
  if (!renderer || !active || document.hidden || timestamp - prev < 31) return
  const secs = timestamp / 1000, dt = Math.min(.1, (timestamp - prev) / 1000)
  prev = timestamp
  if (timestamp - lastFrame > 300) {
    lastFrame = timestamp
    const messages: Record<number, string> = {}
    const now = props.now
    for (const msg of props.world.messages) {
      if (msg.channel !== 'NOTE' && now - msg.at < 6500 && now >= msg.at - 1500 && msg.authorId > 0) messages[msg.authorId] = msg.text.slice(0, 42)
    }
    if (Object.keys(messages).length || Object.keys(messageBy.value).length) messageBy.value = messages
  }
  props.world.rooms.forEach(r => pin('r' + r.id, 6 + 12 * r.index, -.23, 12.48))
  students.forEach(c => tickCharacter(c, secs, dt))
  placeLabels()
  cats.forEach(({ actor, shadow }, i) => {
    const next = secs * (cats.length === 1 ? .14 : .43) + i * 1.67
    const x = cats.length === 1 ? 18 + Math.cos(next) * 16 : 6 + 12 * (i % 3) + Math.cos(next) * 4
    const z = i < 3 ? 10.4 : 11.34
    actor.root.position.set(x, .06, z)
    shadow.position.set(x, .097, z)
    shadow.scale.set(.8, .5, 1)
    actor.root.rotation.y = Math.sin(next) > 0 ? -Math.PI / 2 : Math.PI / 2
    actor.update('WALK', secs)
  })
  renderer.render(scene, camera)
}


const pointers = new Map<number, THREE.Vector2>()
let dragging = false, rotating = false, pinched = false
const start = new THREE.Vector2()
const previous = new THREE.Vector2()
function ground(clientX: number, clientY: number) {
  const rect = container.value!.getBoundingClientRect()
  ray.setFromCamera(new THREE.Vector2((clientX - rect.left) * 2 / width - 1, 1 - (clientY - rect.top) * 2 / height), camera)
  return ray.ray.intersectPlane(plane, new THREE.Vector3())
}
function down(e: PointerEvent) {
  if (!renderer || !(e.target instanceof HTMLCanvasElement)) return
  e.target.setPointerCapture(e.pointerId)
  pointers.set(e.pointerId, new THREE.Vector2(e.clientX, e.clientY))
  if (pointers.size === 1) {
    dragging = false
    rotating = e.button === 2 || e.shiftKey
    pinched = false
    start.set(e.clientX, e.clientY)
    previous.copy(start)
  } else pinched = true
}

function drag(e: PointerEvent) {
  const cursor = pointers.get(e.pointerId)
  if (!cursor) return
  const other = Array.from(pointers.values()).find(p => p !== cursor)
  if (other) {
    const was = cursor.distanceTo(other)
    cursor.set(e.clientX, e.clientY)
    if (was > 1) view.scale = clamp(view.scale * cursor.distanceTo(other) / was, .6, 5)
    updateCamera()
    return
  }
  cursor.set(e.clientX, e.clientY)
  if (pinched || (!dragging && cursor.distanceTo(start) < 5)) return
  dragging = true
  if (rotating) {
    view.yaw = (view.yaw + (previous.x - e.clientX) * .008) % (Math.PI * 2)
  } else {
    const a = ground(previous.x, previous.y), b = ground(e.clientX, e.clientY)
    if (a && b) {
      view.x = clamp(view.x + a.x - b.x, 0, 36)
      view.z = clamp(view.z + a.z - b.z, 0, 12)
    }
  }
  previous.copy(cursor)
  updateCamera()
}

function up(e: PointerEvent) {
  if (!pointers.delete(e.pointerId)) return
  if (dragging || pinched || rotating || e.type === 'pointercancel' || e.button !== 0) {
    if (!pointers.size) save()
    return
  }
  const worldPoint = ground(e.clientX, e.clientY)
  const hit = ray.intersectObjects(Array.from(students.values()).map(c => c.actor.root), true)[0]
  if (hit) {
    let object: THREE.Object3D | null = hit.object
    while (object && object.parent !== scene) object = object.parent
    for (const [id, character] of students) {
      if (character.actor.root === object) {
        emit('player', id)
        return
      }
    }
  }
  if (worldPoint && worldPoint.x >= 0 && worldPoint.x <= 36 && worldPoint.z >= 0 && worldPoint.z <= 12) {
    emit('move', Math.round(worldPoint.x * 100) / 100, Math.round(worldPoint.z * 100) / 100)
  }
}

function wheel(e: WheelEvent) {
  if (!renderer) return
  const before = ground(e.clientX, e.clientY)
  const amount = clamp(e.deltaY * (e.deltaMode ? 16 : 1), -200, 200)
  view.scale = clamp(view.scale * Math.exp(-amount * .0017), .6, 5)
  updateCamera()
  const after = ground(e.clientX, e.clientY)
  if (before && after) {
    view.x = clamp(view.x + before.x - after.x, 0, 36)
    view.z = clamp(view.z + before.z - after.z, 0, 12)
    updateCamera()
  }
  save()
}

watch(() => props.world, synchronize)
onMounted(() => {
  const host = container.value!
  try {
    renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true, powerPreference: 'low-power' })
  } catch {
    fallback.value = true
    return
  }
  const canvas = renderer.domElement
  canvas.setAttribute('aria-label', '寝室全景。点地面移动，拖动平移，右键拖动旋转，滚轮缩放')
  host.prepend(canvas)
  building = makeDiorama(scene)
  function resize() {
    width = Math.max(1, host.clientWidth)
    height = Math.max(1, host.clientHeight)
    renderer!.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.6))
    renderer!.setSize(width, height, false)
    updateCamera()
  }
  resize()
  restore()
  updateCamera()
  observer = new ResizeObserver(resize)
  observer.observe(host)
  synchronize()
  frame = requestAnimationFrame(animate)
  canvas.addEventListener('webglcontextlost', e => {
    e.preventDefault()
    active = false
  })
  canvas.addEventListener('webglcontextrestored', () => { active = true })
})
onBeforeUnmount(() => {
  cancelAnimationFrame(frame)
  observer?.disconnect()
  students.forEach(dropActor)
  cats.forEach(dropActor)
  shadowGeometry.dispose()
  shadowMaterial.dispose()
  building?.dispose()
  renderer?.dispose()
  renderer?.domElement.remove()
})
</script>

<template>
  <div ref="container" class="dorm-world" @pointerdown="down" @pointermove="drag"
    @pointerup="up" @pointercancel="up" @wheel.prevent="wheel" @contextmenu.prevent>
    <p v-if="fallback" class="no-gl">当前浏览器无法启动 3D 画面，请开启硬件加速并重新加载。</p>
    <template v-else>
      <button v-for="room in world.rooms" :key="'r' + room.id" :ref="el => tag('r' + room.id, el)"
        class="map-label door" type="button" :style="{ color: palettes[room.index].ink }"
        :title="'查看 ' + room.name" @click.stop="focusRoom(room.index); emit('focus', room.index)">
        <i :style="{ backgroundColor: '#' + palettes[room.index].quilt.toString(16).padStart(6,'0') }" />
        <span>{{ room.name }}</span>
      </button>
      <button v-for="p in world.players" :key="'p' + p.id" :ref="el => tag('p' + p.id, el)"
        class="map-label human" type="button" :class="{ me: p.id === world.me, offline: !p.online, tagged: p.activity }"
        :title="p.activity ? p.nickname + ' · ' + statusName(p.activity) + ' · ' + p.activity.text + ' · 还剩 ' + remaining(p.activity, now) : p.nickname"
        @click.stop="emit('player', p.id)">
        <span class="name"><i :class="{ lit: p.online }"></i>{{ p.nickname }}</span>
        <span v-if="p.activity" class="doing" :class="{ leisure: p.activity.kind === 'LEISURE' }">
          <Monitor v-if="p.activity.kind === 'WORK'" :size="13" aria-label="工作" />
          <Coffee v-else :size="13" aria-label="休闲" />
          <span>{{ p.activity.text }}</span>
          <time>{{ remaining(p.activity, now) }}</time>
        </span>
        <b v-if="messageBy[p.id]" class="quote">{{ messageBy[p.id] }}</b>
      </button>
    </template>
  </div>
</template>

<style scoped>
.dorm-world {
  position: absolute;
  inset: 0;
  overflow: hidden;
  isolation: isolate;
  touch-action: none;
  user-select: none;
}
.dorm-world :deep(canvas) { display: block; width: 100%; height: 100%; cursor: grab; }
.dorm-world :deep(canvas:active) { cursor: grabbing; }
.map-label {
  position: absolute;
  display: flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
  box-sizing: border-box;
  transform: translate(-250%, -250%);
  top: 0;
  left: 0;
  padding: 4px 9px;
  border-radius: 7px;
  border: 2px solid;
  background: #fff5db;
  font: 800 clamp(11px,1vw,15px)/1.15 "Microsoft YaHei UI", sans-serif;
  gap: 5px;
  box-shadow: 0 2px 0 currentColor;
  cursor: pointer;
}
.map-label:hover { filter: brightness(1.09); }
.map-label span { overflow: hidden; max-width: 8em; text-overflow: ellipsis; }
.map-label i { display: inline-block; width: 8px; height: 8px; border-radius: 2px; background: #a9b8b9; }
.human {
  font-size: clamp(10px, .91vw, 13px);
  padding: 3px 7px;
  color: #fffdf0;
  background: #334658e8;
  border: 1px solid #2a3d51;
  box-shadow: 0 2px 0 #26344b44;
}
.human i { border-radius: 50%; width: 7px; height: 7px; }
.human i.lit { background: #59ef95; }
.human.offline {
  font-size: 10px;
  font-weight: 600;
  opacity: .86;
  background: #3a3f50cd;
  padding: 2px 5px;
  border: 0;
}
.human.offline i { display: none; }
.human.offline span { max-width: 4em; }
.human.offline:hover { opacity: 1; background: #38485b; }
.human.me { color: #533921; background: #ffdd7a; border-color: #7b5025; }
.human.me i.lit { background: #128752; }
.human .name { display: block; text-align: center }
.human .name i { margin-right: 4px; vertical-align: 1px }
.human.tagged { flex-direction: column; gap: 3px; border: 2px solid #443642; padding: 4px 4px 3px; border-radius: 9px }
.human.tagged span.doing {
  display: flex; align-items: center; gap: 4px; padding: 3px 6px; border-radius: 5px;
  background: #d6f1ff; color: #274c67; font-size: 12px; line-height: 1.3; max-width: none;
}
.human.tagged .doing.leisure { background: #dcf3ce; color: #315749 }
.human.tagged .doing span { max-width: 10em; white-space: pre }
.doing time { font-weight: 600; font-size: 10px; opacity: .86; margin-left: 2px; font-variant-numeric: tabular-nums }
@media (max-width: 800px) {
  .human.tagged .doing span { max-width: 6em }
  .human.tagged span.doing { padding: 2px 3px; font-size: 11px }
}
.quote {
  position: absolute;
  border: 2px solid #694533;
  border-radius: 10px;
  background: #fff8e9;
  font: 600 13px/1.5 "Microsoft YaHei UI", sans-serif;
  width: max-content;
  max-width: min(180px,45vw);
  white-space: normal;
  overflow-wrap: anywhere;
  box-shadow: 0 2px 0 #694533;
  color: #493740;
  padding: 4px 9px;
  bottom: calc(100% + 7px);
}
.no-gl {
  margin: 40vh auto 0;
  background: #fff9e6;
  color: #533921;
  border-radius: 9px;
  width: fit-content;
  max-width: 90%;
  padding: 18px;
}
@media(max-width: 700px) {
  .map-label { padding: 3px 5px; gap: 3px; }
  .map-label span { max-width: 5.5em; }
}
</style>

