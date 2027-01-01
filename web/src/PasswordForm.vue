<script setup lang="ts">
import { ref } from 'vue'
import { KeyRound } from 'lucide-vue-next'
const props = defineProps<{ first: boolean; busy: boolean }>()
const emit = defineEmits<{ submit: [oldPassword: string, password: string]; cancel: [] }>()
const oldPassword = ref('')
const password = ref('')
const check = ref('')
const error = ref('')
function submit() {
  if (props.busy) return
  error.value = ''
  if (check.value !== password.value) error.value = '两次输入的新密码不一致'
  else if (new TextEncoder().encode(password.value).length > 72) error.value = '新密码最多 72 字节'
  else emit('submit', oldPassword.value, password.value)
}
</script>
<template>
  <div class="backdrop">
    <form role="dialog" aria-modal="true" aria-label="修改密码" @submit.prevent="submit">
      <h2><KeyRound />{{ first ? '入住前，换个新密码' : '修改密码' }}</h2>
      <label>{{ first ? '楼长提供的初始密码' : '原密码' }}
        <input required v-model="oldPassword" type="password" name="oldPassword" autocomplete="current-password" />
      </label>
      <label>新密码
        <input required v-model="password" type="password" name="password" autocomplete="new-password"
          minlength="8" maxlength="64" placeholder="8 至 64 个字符" />
      </label>
      <label>再输入一次新密码
        <input required v-model="check" type="password" name="confirmPassword" autocomplete="new-password" />
      </label>
      <p v-if="error" role="alert">{{ error }}</p>
      <footer>
        <button type="button" :disabled="busy" @click="emit('cancel')">{{ first ? '退出登录' : '取消' }}</button>
        <button :disabled="busy">保存并重新登录</button>
      </footer>
    </form>
  </div>
</template>
<style scoped>
.backdrop { position: fixed; inset: 0; z-index: 60; display: grid; place-items: center; overflow: auto; background: #302940b5; }
form { width: min(82vw, 330px); padding: 24px; background: #fff2d8; border: 3px solid; border-radius: 18px; box-shadow: 0 6px; }
h2, footer { display: flex; align-items: center; gap: 10px; margin: 0; }
h2 { font-size: 20px; }
label { display: block; margin-top: 16px; font-size: 14px; font-weight: 700; }
input, button { padding: 10px 12px; border: 2px solid #4c3743; border-radius: 9px; color: #453546; }
input { box-sizing: border-box; width: 100%; margin-top: 5px; background: #fffdf7; }
button { background: #ffbb67; box-shadow: 0 2px #4c3743; font-weight: 700; }
button:first-child { background: #fffcf0; }
p { color: #a04933; }
footer { justify-content: end; margin-top: 20px; }
</style>
