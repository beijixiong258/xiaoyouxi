<script setup lang="ts">
import { ref } from 'vue'
import { ArrowRight, Eye, EyeOff, KeyRound, LoaderCircle, LockKeyhole, UserRound } from 'lucide-vue-next'
import PixelArt from './PixelArt.vue'

const props = defineProps<{ name: string; busy: boolean; error: string }>()
const gameTitle = document.title
const emit = defineEmits<{ login: [username: string, password: string] }>()
const username = ref('')
const password = ref('')
const visible = ref(false)

function login() {
  if (!props.busy && username.value.trim() && password.value) {
    emit('login', username.value.trim(), password.value)
  }
}
</script>

<template>
  <main class="gate">
    <div class="panorama" aria-hidden="true"></div>
    <div class="stars" aria-hidden="true"><i></i><i></i><i></i><i></i></div>
    <div class="entrance">
      <header>
        <h1>{{ gameTitle }}</h1>
        <p v-if="name && name !== gameTitle">{{ name }}</p>
      </header>
      <form @submit.prevent="login" :aria-busy="busy">
        <div class="nameplate">
          <PixelArt name="house" class="house" />
          <h2>欢迎回寝</h2>
        </div>
        <label for="resident-name">用户名</label>
        <div class="field">
          <UserRound :size="19" aria-hidden="true" />
          <input v-model="username" id="resident-name" name="username" placeholder="输入用户名"
            required maxlength="24" autocomplete="username" autocapitalize="none" :spellcheck="false" />
        </div>
        <label for="resident-password">密码</label>
        <div class="field">
          <LockKeyhole :size="19" aria-hidden="true" />
          <input v-model="password" id="resident-password" name="password" placeholder="输入密码"
            required maxlength="64" autocomplete="current-password" :type="visible ? 'text' : 'password'" />
          <button class="reveal" type="button" :aria-label="visible ? '隐藏密码' : '显示密码'" @click="visible = !visible">
            <EyeOff v-if="visible" :size="19" /><Eye v-else :size="19" />
          </button>
        </div>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <button class="enter" type="submit" :disabled="busy">
          {{ busy ? '开门中…' : '进入宿舍' }}
          <LoaderCircle v-if="busy" class="spin" :size="19" aria-hidden="true" />
          <ArrowRight v-else :size="20" :stroke-width="2.7" aria-hidden="true" />
        </button>
        <p class="help"><KeyRound :size="15" aria-hidden="true" />账号由楼长分配，忘记密码请找楼长</p>
      </form>
    </div>
  </main>
</template>

<style scoped>
.gate, .gate * { box-sizing: border-box; }
.gate {
  --ink: #382840;
  position: relative;
  isolation: isolate;
  overflow: hidden;
  width: 100%;
  height: 100dvh;
  overflow-y: auto;
  background: #171d42;
  color: var(--ink);
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
}
.panorama {
  position: absolute;
  inset: 0;
  z-index: -2;
  min-height: 570px;
  background: url('/night-dorm.svg') 24% bottom / cover no-repeat;
  image-rendering: pixelated;
}
.entrance {
  width: min(86%, 1450px);
  margin-inline: auto;
  min-height: max(570px, 100dvh);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}
header { align-self: flex-start; padding-top: max(58px, 12vh); color: #fff0cd; }
h1, h2, p { margin: 0; }
h1 {
  font: 900 clamp(38px, 4.3vw, 76px)/1.25 "Microsoft YaHei", "PingFang SC", sans-serif;
  letter-spacing: .065em;
  text-shadow: 0 4px #844568, 0 7px #171533, 3px 0 #171533, -3px 0 #171533, 0 -3px #171533;
}
header p {
  max-width: 16em;
  overflow-wrap: anywhere;
  margin-top: 1.1em;
  font-size: clamp(15px, 1.25vw, 21px);
  font-weight: 600;
  letter-spacing: .12em;
  text-shadow: 0 2px 1px #2a2248;
}
form {
  width: clamp(354px, 31vw, 430px);
  flex-shrink: 0;
  padding: clamp(28px, 2.5vw, 40px) clamp(26px, 2.6vw, 42px) 26px;
  border: 4px solid var(--ink);
  border-radius: 18px;
  background: #fff3d7;
  box-shadow: inset 0 4px #fffef1, inset 0 -6px #efc793, 0 6px #a96858, 0 10px var(--ink), 0 18px 40px #14133066;
}
.nameplate { display: flex; gap: 12px; align-items: center; margin-bottom: 24px; }
.house { width: 44px; height: 44px; }
h2 { font-size: 26px; letter-spacing: .07em; font-weight: 900; }
label { display: block; margin-bottom: 8px; font-size: 14px; font-weight: 700; letter-spacing: .06em; }
.field {
  display: flex;
  gap: 10px;
  align-items: center;
  padding-left: 13px;
  border: 2px solid #71524c;
  border-radius: 9px;
  color: #826657;
  background: #fffdf1;
  box-shadow: inset 0 3px #f5e7c9;
}
.field + label { margin-top: 18px; }
.field:focus-within { border-color: #763e39; outline: 3px solid #ffc868; }
input, button {
  font: inherit;
  color: inherit;
  background: none;
  padding: 0;
  border: 0;
}
input { flex: 1; min-width: 0; height: 45px; font-size: 16px; outline: none; color: var(--ink); }
input::placeholder { color: #998573; font-size: 14px; }
button { cursor: pointer; display: flex; justify-content: center; align-items: center; }
button:focus-visible { outline: 3px solid #386693; outline-offset: 2px; }
.reveal { height: 43px; width: 42px; border-radius: 6px; }
.reveal:hover { color: var(--ink); }
.error { margin-top: 14px; font-size: 14px; color: #a32b24; }
.enter {
  width: 100%;
  margin-top: 28px;
  gap: 10px;
  height: 52px;
  font-weight: 800;
  font-size: 17px;
  letter-spacing: .1em;
  background: #ffba55;
  border: 3px solid var(--ink);
  border-radius: 10px;
  box-shadow: inset 0 3px #ffe29b, inset 0 -4px #e8863a, 0 4px var(--ink);
}
.enter:hover { background: #ffcb69; }
.enter:active:not(:disabled) { transform: translateY(3px); box-shadow: inset 0 3px #df8036, 0 1px var(--ink); }
.enter:disabled { cursor: wait; }
.help { margin-top: 25px; display: flex; align-items: center; gap: 7px; justify-content: center; font-size: 12px; color: #775b50; }
.stars i {
  position: absolute;
  top: 8%;
  left: 32%;
  z-index: -1;
  width: 3px;
  height: 3px;
  background: #fffad5;
  box-shadow: 3px 0 #ffcf80, -3px 0 #ffcf80, 0 3px #ffcf80, 0 -3px #ffcf80;
  animation: twinkle 3s steps(4) infinite alternate;
}
.stars i:nth-child(2) { top: 28%; left: 44%; animation-delay: -2s; }
.stars i:nth-child(3) { top: 13%; left: 90%; animation-delay: -1s; }
.stars i:nth-child(4) { top: 22%; left: 4%; animation-delay: -2.5s; }
.spin { animation: spin 1s linear infinite; }
@keyframes twinkle { from { opacity: .25; } to { opacity: 1; } }
@keyframes spin { to { transform: rotate(1turn); } }
@media (min-aspect-ratio: 2/1) {
  .panorama { background-size: 100% 100%; }
}
@media (max-width: 860px), (max-aspect-ratio: 10/11) {
  .panorama {
    height: max(328px, calc(100dvh - 435px));
    min-height: 0;
    background-size: min(178%, 1070px) 100%;
    background-position: left bottom;
    mask-image: linear-gradient(black 97%, transparent);
  }
  .entrance {
    width: min(92%, 400px);
    flex-direction: column;
    justify-content: flex-start;
    gap: 0;
    padding-bottom: 38px;
  }
  header {
    padding: 30px 0 0 3%;
    text-align: left;
    width: 100%;
    min-height: max(328px, calc(100dvh - 435px));
  }
  header p { margin-top: 12px; font-size: clamp(12px, 3.6vw, 14px); }
  h1 { font-size: clamp(30px, 8.5vw, 42px); }
  form { width: 100%; padding: 18px 22px 21px; }
  .nameplate { margin-bottom: 14px; }
  .house { width: 36px; height: 36px; }
  h2 { font-size: 22px; }
  .field + label { margin-top: 11px; }
  .help { margin-top: 19px; font-size: 11px; }
  .enter { margin-top: 18px; }
}
@media (min-width: 601px) and (max-width: 860px), (min-width: 601px) and (max-aspect-ratio: 10/11) {
  .panorama { background-size: 100% 100%; }
  header { padding-left: 0; transform: translateX(calc(200px - 47vw)); }
  h1 { font-size: 34px; }
}
@media (prefers-reduced-motion: reduce) {
  .stars i, .spin { animation: none; }
}
</style>
