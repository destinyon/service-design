<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { changePassword, clearSession, getStoredUser } from '../services/weatherApi'

const router = useRouter()
const user = ref(getStoredUser())
const loading = ref(false)
const message = ref('')
const error = ref('')
const form = reactive({ oldPassword: '', newPassword: '', repeatPassword: '' })

async function submitPassword() {
  error.value = ''
  message.value = ''
  if (form.newPassword !== form.repeatPassword) {
    error.value = '两次新密码不一致'
    return
  }
  loading.value = true
  try {
    await changePassword(form.oldPassword, form.newPassword)
    form.oldPassword = ''
    form.newPassword = ''
    form.repeatPassword = ''
    message.value = '密码已更新'
  } catch (err) {
    error.value = err instanceof Error ? err.message : '修改密码失败'
  } finally {
    loading.value = false
  }
}

function logout() {
  clearSession()
  user.value = null
  void router.push('/login')
}
</script>

<template>
  <main class="settings-page">
    <section class="settings-panel">
      <div class="section-title">
        <h2>账号设置</h2>
      </div>
      <form v-if="user" class="password-form" @submit.prevent="submitPassword">
        <label>
          原密码
          <input v-model="form.oldPassword" type="password" autocomplete="current-password" />
        </label>
        <label>
          新密码
          <input v-model="form.newPassword" type="password" autocomplete="new-password" />
        </label>
        <label>
          确认新密码
          <input v-model="form.repeatPassword" type="password" autocomplete="new-password" />
        </label>
        <div class="actions">
          <button type="submit" :disabled="loading">保存密码</button>
          <button class="danger" type="button" @click="logout">退出登录</button>
        </div>
        <p v-if="message" class="message">{{ message }}</p>
        <p v-if="error" class="error">{{ error }}</p>
      </form>
      <div v-else class="empty-state">
        <RouterLink to="/login">登录后修改设置</RouterLink>
      </div>
    </section>
  </main>
</template>

<style scoped>
.settings-page {
  padding: 24px;
}

.settings-panel {
  max-width: 720px;
  padding: 22px;
  border: 1px solid #d7e7f0;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 16px 40px rgba(25, 86, 120, 0.1);
}

.section-title h2 {
  margin: 0 0 18px;
  color: #0a5276;
}

.password-form {
  display: grid;
  gap: 14px;
}

label {
  display: grid;
  gap: 7px;
  color: #526979;
}

input {
  height: 40px;
  border: 1px solid #cde1ec;
  border-radius: 8px;
  padding: 0 12px;
}

.actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

button,
.empty-state a {
  min-height: 38px;
  border: 0;
  border-radius: 8px;
  padding: 0 14px;
  color: #fff;
  background: #0b6f9f;
  cursor: pointer;
  text-decoration: none;
  display: inline-grid;
  place-items: center;
}

.danger {
  background: #b93838;
}

.message,
.error {
  margin: 0;
}

.message {
  color: #0d766f;
}

.error {
  color: #b93838;
}

.empty-state {
  padding: 20px;
  border: 1px dashed #cfe1ec;
  border-radius: 8px;
}
</style>
