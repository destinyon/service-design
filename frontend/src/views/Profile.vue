<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import {
  clearSession,
  getStoredUser,
  loadCity,
  loadDashboard,
  removeFavorite,
  updateFavoritePriority,
  updateProfile,
  uploadAvatar
} from '../services/weatherApi'
import type { AuthUser, NormalizedCity, UserDashboard } from '../types/weather'

const router = useRouter()
const user = ref<AuthUser | null>(getStoredUser())
const dashboard = ref<UserDashboard | null>(null)
const cityCache = reactive<Record<string, NormalizedCity>>({})
const loading = ref(false)
const savingProfile = ref(false)
const uploading = ref(false)
const error = ref('')
const message = ref('')
const priorityDrafts = reactive<Record<string, number>>({})
const profileForm = reactive({ displayName: '', email: '' })

const sortedFavorites = computed(() => dashboard.value?.favorites || [])
const comments = computed(() => dashboard.value?.comments || [])
const avatarUrl = computed(() => dashboard.value?.profile.avatarUrl || '/default-avatar.svg')

async function refresh() {
  user.value = getStoredUser()
  if (!user.value) {
    await router.push('/login')
    return
  }
  loading.value = true
  error.value = ''
  try {
    dashboard.value = await loadDashboard()
    profileForm.displayName = dashboard.value.profile.displayName
    profileForm.email = dashboard.value.profile.email
    for (const item of dashboard.value.favorites) {
      if (item.city) priorityDrafts[item.city.code] = item.priority || 0
    }
    await loadCommentCities()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '个人主页加载失败'
    clearSession()
    user.value = null
  } finally {
    loading.value = false
  }
}

async function loadCommentCities() {
  const cityCodes = Array.from(new Set(comments.value.map((comment) => comment.cityCode)))
  await Promise.all(cityCodes.map(async (code) => {
    if (cityCache[code]) return
    try {
      cityCache[code] = await loadCity(code)
    } catch {
      cityCache[code] = { code, displayName: code }
    }
  }))
}

async function saveProfile() {
  savingProfile.value = true
  message.value = ''
  error.value = ''
  try {
    const profile = await updateProfile(profileForm.displayName, profileForm.email)
    if (dashboard.value) dashboard.value.profile = profile
    window.dispatchEvent(new CustomEvent('weather-auth-changed'))
    message.value = '个人信息已保存'
  } catch (err) {
    error.value = err instanceof Error ? err.message : '保存失败'
  } finally {
    savingProfile.value = false
  }
}

async function handleAvatarChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploading.value = true
  message.value = ''
  error.value = ''
  try {
    const profile = await uploadAvatar(file)
    if (dashboard.value) dashboard.value.profile = profile
    window.dispatchEvent(new CustomEvent('weather-auth-changed'))
    message.value = '头像已上传'
  } catch (err) {
    error.value = err instanceof Error ? err.message : '头像上传失败'
  } finally {
    uploading.value = false
    input.value = ''
  }
}

async function savePriority(cityCode: string) {
  await updateFavoritePriority(cityCode, Number(priorityDrafts[cityCode] || 0))
  await refresh()
}

async function deleteFavorite(cityCode: string) {
  await removeFavorite(cityCode)
  await refresh()
}

function cityLabel(cityCode: string) {
  return cityCache[cityCode]?.displayName || cityCode
}

function cityProvince(cityCode: string) {
  return cityCache[cityCode]?.provinceName || ''
}

function formatDate(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}

onMounted(() => {
  void refresh()
})
</script>

<template>
  <main class="profile-page">
    <section class="profile-hero">
      <img :src="avatarUrl" alt="用户头像" />
      <div>
        <h2>{{ dashboard?.profile.displayName || user?.username }}</h2>
        <p>{{ dashboard?.profile.username }} · {{ dashboard?.profile.role }}</p>
      </div>
      <label class="avatar-upload">
        {{ uploading ? '上传中...' : '上传头像' }}
        <input type="file" accept="image/png,image/jpeg,image/webp,image/gif" :disabled="uploading" @change="handleAvatarChange" />
      </label>
    </section>

    <div class="profile-grid">
      <section class="panel profile-card">
        <div class="section-head">
          <h2>个人信息</h2>
        </div>
        <form class="profile-form" @submit.prevent="saveProfile">
          <label>
            昵称
            <input v-model.trim="profileForm.displayName" maxlength="64" />
          </label>
          <label>
            邮箱
            <input v-model.trim="profileForm.email" type="email" />
          </label>
          <label>
            注册时间
            <input :value="formatDate(dashboard?.profile.createdAt || '')" disabled />
          </label>
          <button type="submit" :disabled="savingProfile">保存信息</button>
        </form>
      </section>

      <section class="panel favorite-panel">
        <div class="section-head">
          <h2>收藏城市</h2>
        </div>
        <div v-if="sortedFavorites.length" class="favorite-list">
          <article v-for="favorite in sortedFavorites" :key="favorite.favoriteId" class="favorite-item">
            <div>
              <RouterLink v-if="favorite.city" :to="{ path: '/', query: { city: favorite.city.code } }">
                {{ favorite.city.cityName || favorite.city.name || favorite.city.code }}
              </RouterLink>
              <b v-else>未知城市</b>
              <p>{{ favorite.city?.provinceName || '未知省份' }} · {{ formatDate(favorite.createdAt) }}</p>
            </div>
            <div v-if="favorite.city" class="priority-tools">
              <input v-model.number="priorityDrafts[favorite.city.code]" type="number" min="0" max="999" />
              <button type="button" @click="savePriority(favorite.city.code)">保存</button>
              <button type="button" class="danger" @click="deleteFavorite(favorite.city.code)">移除</button>
            </div>
          </article>
        </div>
        <div v-else class="empty-state">暂无收藏城市。</div>
      </section>

      <section class="panel comment-panel">
        <div class="section-head">
          <h2>我的评论</h2>
        </div>
        <div v-if="comments.length" class="comment-list">
          <RouterLink
            v-for="comment in comments"
            :key="comment.id"
            class="comment-item"
            :to="{ path: '/', query: { city: comment.cityCode, comment: comment.id } }"
          >
            <div class="comment-meta">
              <b>{{ cityLabel(comment.cityCode) }}</b>
              <span>{{ cityProvince(comment.cityCode) }} · {{ formatDate(comment.createdAt) }}</span>
            </div>
            <div v-if="comment.replyToUsername" class="reply-context">回复 {{ comment.replyToUsername }}：{{ comment.replyToContent }}</div>
            <p>{{ comment.content }}</p>
          </RouterLink>
        </div>
        <div v-else class="empty-state">暂无评论。</div>
      </section>
    </div>

    <p v-if="message" class="message">{{ message }}</p>
    <p v-if="error" class="error">{{ error }}</p>
    <div v-if="loading" class="loading-mask">加载中...</div>
  </main>
</template>

<style scoped>
.profile-page {
  padding: 24px;
  color: #1f2f46;
}

.profile-hero {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 22px;
  border-radius: 8px;
  color: #fff;
  background: linear-gradient(105deg, #0a5276, #1590b6 55%, #42a992);
  box-shadow: 0 18px 42px rgba(30, 98, 138, 0.18);
}

.profile-hero img {
  width: 86px;
  height: 86px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid rgba(255, 255, 255, 0.72);
}

.profile-hero h2,
.profile-hero p {
  margin: 0;
}

.profile-hero p {
  margin-top: 7px;
  opacity: 0.86;
}

.avatar-upload {
  margin-left: auto;
  min-height: 38px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  padding: 0 14px;
  color: #0a5276;
  background: #fff;
  cursor: pointer;
}

.avatar-upload input {
  display: none;
}

.profile-grid {
  margin-top: 18px;
  display: grid;
  grid-template-columns: 0.82fr 1.18fr;
  gap: 18px;
}

.comment-panel {
  grid-column: 1 / -1;
}

.panel {
  padding: 18px;
  border: 1px solid rgba(203, 224, 236, 0.96);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 18px 40px rgba(39, 99, 128, 0.1);
}

.section-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.section-head h2 {
  margin: 0;
  color: #0f5d87;
}

.profile-form {
  display: grid;
  gap: 12px;
}

label {
  display: grid;
  gap: 7px;
  color: #526979;
}

input {
  height: 38px;
  border: 1px solid #cfe1ec;
  border-radius: 8px;
  padding: 0 10px;
}

button {
  min-height: 36px;
  border: 0;
  border-radius: 8px;
  padding: 0 12px;
  color: #fff;
  background: #0b6f9f;
  cursor: pointer;
}

.favorite-list,
.comment-list {
  display: grid;
  gap: 12px;
}

.favorite-item {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 12px;
  align-items: center;
  padding: 14px;
  border: 1px solid #d5e6f0;
  border-radius: 8px;
  background: #fff;
}

.favorite-item a,
.comment-item {
  color: #0a5276;
  text-decoration: none;
  font-weight: 700;
}

.favorite-item p,
.comment-item p {
  margin: 6px 0 0;
  color: #647a87;
  font-weight: 400;
}

.priority-tools {
  display: flex;
  gap: 8px;
}

.priority-tools input {
  width: 74px;
}

.danger {
  background: #b93838;
}

.comment-item {
  display: block;
  padding: 14px;
  border: 1px solid #d5e6f0;
  border-radius: 8px;
  background: #fff;
}

.comment-meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.comment-meta span {
  color: #8798a3;
  font-size: 12px;
  font-weight: 400;
}

.reply-context {
  margin-top: 8px;
  padding: 8px 10px;
  border-radius: 8px;
  color: #59717f;
  background: #f1f8fb;
  font-size: 13px;
  font-weight: 400;
}

.empty-state,
.error,
.message,
.loading-mask {
  padding: 18px;
  border-radius: 8px;
  background: #fbfdff;
  border: 1px dashed #d2e4ee;
  color: #778893;
}

.error {
  color: #b93838;
}

.message {
  color: #0d766f;
}

@media (max-width: 900px) {
  .profile-grid,
  .favorite-item {
    grid-template-columns: 1fr;
  }

  .profile-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .avatar-upload {
    margin-left: 0;
  }
}
</style>
