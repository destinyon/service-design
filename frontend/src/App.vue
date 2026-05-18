<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { clearSession, getStoredUser, loadDashboard } from './services/weatherApi'
import type { AuthUser, UserDashboard } from './types/weather'

const route = useRoute()
const router = useRouter()
const collapsed = ref(false)
const user = ref<AuthUser | null>(getStoredUser())
const dashboard = ref<UserDashboard | null>(null)

const isAuthPage = computed(() => route.name === 'login')
const avatarUrl = computed(() => dashboard.value?.profile.avatarUrl || user.value?.avatarUrl || '/default-avatar.svg')
const displayName = computed(() => dashboard.value?.profile.displayName || user.value?.displayName || user.value?.username || '未登录')

async function refreshUser() {
  user.value = getStoredUser()
  if (!user.value) {
    dashboard.value = null
    return
  }
  try {
    dashboard.value = await loadDashboard()
  } catch {
    dashboard.value = null
  }
}

function logout() {
  clearSession()
  dashboard.value = null
  user.value = null
  void router.push('/login')
}

onMounted(() => {
  void refreshUser()
  window.addEventListener('weather-auth-changed', refreshUser)
})

onUnmounted(() => {
  window.removeEventListener('weather-auth-changed', refreshUser)
})
</script>

<template>
  <router-view v-if="isAuthPage" />
  <div v-else class="shell" :class="{ collapsed }">
    <aside class="sidebar">
      <button class="collapse-btn" type="button" title="收起菜单" @click="collapsed = !collapsed">
        {{ collapsed ? '☰' : '‹' }}
      </button>
      <div class="brand-mark">
        <span>云</span>
        <strong>天气庄园</strong>
      </div>
      <nav class="nav-list">
        <RouterLink to="/" title="天气台"><span>☁</span><b>天气台</b></RouterLink>
        <RouterLink to="/profile" title="我的"><span>◎</span><b>我的</b></RouterLink>
        <RouterLink to="/settings" title="设置"><span>⚙</span><b>设置</b></RouterLink>
      </nav>
    </aside>

    <div class="shell-main">
      <header class="shell-top">
        <div>
          <p>Weather Manor</p>
          <h1>{{ route.name === 'profile' ? '我的' : route.name === 'settings' ? '设置' : '天气台' }}</h1>
        </div>
        <div class="account-box">
          <RouterLink v-if="!user" class="login-link" to="/login">登录 / 注册</RouterLink>
          <template v-else>
            <RouterLink class="avatar-link" to="/profile">
              <img :src="avatarUrl" alt="用户头像" />
              <span>{{ displayName }}</span>
            </RouterLink>
            <button type="button" @click="logout">退出</button>
          </template>
        </div>
      </header>
      <router-view />
    </div>
  </div>
</template>

<style scoped>
.shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 228px minmax(0, 1fr);
  color: #183245;
}

.shell.collapsed {
  grid-template-columns: 76px minmax(0, 1fr);
}

.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  padding: 18px 14px;
  background: #0a5276;
  color: #fff;
  box-shadow: 12px 0 30px rgba(10, 82, 118, 0.18);
}

.collapse-btn {
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 8px;
  color: #fff;
  background: rgba(255, 255, 255, 0.16);
  cursor: pointer;
}

.brand-mark {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 18px 0 26px;
}

.brand-mark span {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: #ecb746;
  font-weight: 800;
}

.brand-mark strong,
.nav-list b {
  white-space: nowrap;
}

.collapsed .brand-mark strong,
.collapsed .nav-list b {
  display: none;
}

.nav-list {
  display: grid;
  gap: 8px;
}

.nav-list a {
  min-height: 46px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 12px;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.82);
  text-decoration: none;
}

.nav-list a.router-link-active {
  color: #fff;
  background: rgba(255, 255, 255, 0.18);
}

.nav-list span {
  width: 24px;
  text-align: center;
}

.shell-main {
  min-width: 0;
}

.shell-top {
  min-height: 72px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 12px 28px;
  background: rgba(255, 255, 255, 0.86);
  border-bottom: 1px solid #d9e8f2;
  backdrop-filter: blur(10px);
}

.shell-top p,
.shell-top h1 {
  margin: 0;
}

.shell-top p {
  color: #6b8292;
  font-size: 12px;
}

.shell-top h1 {
  font-size: 24px;
  color: #0a5276;
}

.account-box,
.avatar-link {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar-link,
.login-link,
.account-box button {
  min-height: 38px;
  border: 0;
  border-radius: 8px;
  padding: 0 12px;
  background: #eef7fb;
  color: #0a5276;
  text-decoration: none;
  cursor: pointer;
}

.avatar-link img {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  object-fit: cover;
}

.account-box button {
  background: #d88930;
  color: #fff;
}

@media (max-width: 760px) {
  .shell,
  .shell.collapsed {
    grid-template-columns: 1fr;
  }

  .sidebar {
    position: static;
    height: auto;
    display: flex;
    align-items: center;
    gap: 12px;
    overflow-x: auto;
  }

  .brand-mark {
    margin: 0;
  }

  .nav-list {
    display: flex;
  }

  .shell-top {
    align-items: flex-start;
    flex-direction: column;
    padding: 16px;
  }
}
</style>
