<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login, register } from '../services/weatherApi'

const router = useRouter()
const mode = ref<'login' | 'register'>('login')
const loading = ref(false)
const error = ref('')
const form = reactive({ username: 'why', password: '123456', email: 'why@example.com' })

async function submit() {
  loading.value = true
  error.value = ''
  try {
    if (mode.value === 'login') {
      await login(form.username, form.password)
    } else {
      await register(form.username, form.password, form.email)
    }
    await router.push('/')
  } catch (err) {
    error.value = err instanceof Error ? err.message : '操作失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page">
    <section class="auth-hero">
      <div class="brand-block">
        <span>云</span>
        <h1>天气庄园</h1>
        <p>城市天气、收藏与评论统一工作台</p>
      </div>
      <form class="auth-panel" @submit.prevent="submit">
        <div class="mode-tabs">
          <button type="button" :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</button>
          <button type="button" :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</button>
        </div>
        <label>
          用户名
          <input v-model.trim="form.username" autocomplete="username" />
        </label>
        <label>
          密码
          <input v-model="form.password" type="password" autocomplete="current-password" />
        </label>
        <label v-if="mode === 'register'">
          邮箱
          <input v-model.trim="form.email" type="email" autocomplete="email" />
        </label>
        <button class="submit-btn" type="submit" :disabled="loading">{{ mode === 'login' ? '进入天气台' : '创建账号' }}</button>
        <p v-if="error" class="error">{{ error }}</p>
      </form>
    </section>
  </main>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 28px;
  background:
    linear-gradient(rgba(6, 62, 98, 0.12), rgba(6, 62, 98, 0.2)),
    url('/default-avatar.svg') center 18% / 360px no-repeat,
    linear-gradient(135deg, #0b5b84, #42a992);
}

.auth-hero {
  width: min(920px, 100%);
  min-height: 520px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 380px;
  align-items: center;
  gap: 38px;
  color: #fff;
}

.brand-block span {
  width: 58px;
  height: 58px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  background: #ecb746;
  font-weight: 800;
  font-size: 28px;
}

.brand-block h1 {
  margin: 22px 0 10px;
  font-size: 58px;
  line-height: 1;
}

.brand-block p {
  margin: 0;
  font-size: 18px;
  opacity: 0.9;
}

.auth-panel {
  display: grid;
  gap: 16px;
  padding: 26px;
  border: 1px solid rgba(255, 255, 255, 0.42);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.92);
  color: #173246;
  box-shadow: 0 24px 70px rgba(6, 44, 70, 0.28);
}

.mode-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.mode-tabs button,
.submit-btn {
  min-height: 42px;
  border: 0;
  border-radius: 8px;
  cursor: pointer;
}

.mode-tabs button {
  color: #0b5b84;
  background: #e8f5fb;
}

.mode-tabs button.active,
.submit-btn {
  color: #fff;
  background: #0b6f9f;
}

label {
  display: grid;
  gap: 7px;
  font-size: 14px;
  color: #526979;
}

input {
  height: 42px;
  border: 1px solid #cde1ec;
  border-radius: 8px;
  padding: 0 12px;
  color: #173246;
}

.error {
  margin: 0;
  color: #b93838;
}

@media (max-width: 800px) {
  .auth-hero {
    grid-template-columns: 1fr;
  }

  .brand-block h1 {
    font-size: 42px;
  }
}
</style>
