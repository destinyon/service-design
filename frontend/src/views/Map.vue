<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'
import HourlyForecastMatrix from '../components/HourlyForecastMatrix.vue'
import {
  addComment,
  addFavorite,
  getStoredUser,
  loadChinaMap,
  loadCity,
  loadDashboard,
  loadProvinceMap,
  loadProvinces,
  loadWeather,
  normalizeCity,
  removeFavorite
} from '../services/weatherApi'
import type {
  Attraction,
  AuthUser,
  Comment,
  CommentThread,
  DailyForecast,
  HourlyForecast,
  MapResourceResponse,
  NormalizedCity,
  Province,
  UserDashboard,
  WeatherNow
} from '../types/weather'

const route = useRoute()
const router = useRouter()
const mapChartRef = ref<HTMLElement | null>(null)
const trendChartRef = ref<HTMLElement | null>(null)
const pageRootRef = ref<HTMLElement | null>(null)
const mapChart = shallowRef<echarts.ECharts | null>(null)
const trendChart = shallowRef<echarts.ECharts | null>(null)

const user = ref<AuthUser | null>(getStoredUser())
const dashboard = ref<UserDashboard | null>(null)
const provinces = ref<Province[]>([])
const cities = ref<NormalizedCity[]>([])
const selectedProvinceCode = ref('')
const selectedCityCode = ref('')
const selectedProvince = ref<Province | null>(null)
const selectedCity = ref<NormalizedCity | null>(null)
const weather = ref<WeatherNow | null>(null)
const hourlyForecasts = ref<HourlyForecast[]>([])
const dailyForecasts = ref<DailyForecast[]>([])
const attractions = ref<Attraction[]>([])
const comments = ref<Comment[]>([])
const mapData = ref<{ name: string; value: number; selected?: boolean }[]>([])
const currentMapName = ref('china')
const currentMapLevel = ref<'country' | 'province'>('country')
const currentMapTitle = ref('中国地图')

const mapLoading = ref(false)
const weatherLoading = ref(false)
const serviceError = ref('')
const mapError = ref('')
const weatherError = ref('')
const favoriteLoading = ref(false)
const commentText = ref('')
const replyDrafts = reactive<Record<number, string>>({})
const rootComposerOpen = ref(false)
const activeReplyId = ref<number | null>(null)
const highlightedCommentId = ref<number | null>(null)

let mapRequestId = 0
let weatherRequestId = 0

const weatherStatus = computed(() => {
  if (weatherLoading.value) return '正在获取天气数据...'
  if (weatherError.value) return '获取天气数据失败'
  if (weather.value) return `${weather.value.text} ${weather.value.temperature}°C`
  return '请选择一个城市查看天气'
})

const favoriteCityCodes = computed(() => new Set((dashboard.value?.favorites || []).map((favorite) => favorite.city?.code).filter(Boolean)))
const selectedCityFavorited = computed(() => !!selectedCity.value && favoriteCityCodes.value.has(selectedCity.value.code))

const commentThreads = computed<CommentThread[]>(() => {
  const roots: CommentThread[] = []
  const byId = new Map<number, CommentThread>()
  for (const item of comments.value) {
    if (!item.parentId) {
      const thread = { ...item, replies: [] }
      roots.push(thread)
      byId.set(item.id, thread)
    }
  }
  for (const item of comments.value) {
    if (item.parentId) {
      byId.get(item.parentId)?.replies.push(item)
    }
  }
  return roots
})

const dailyChartData = computed(() =>
  dailyForecasts.value.map((item) => {
    const hourlyTemperatures = hourlyTemperaturesByDay.value.get(dayKeyFromDate(item.date)) || []
    return {
      label: `${item.date} ${item.week}`.trim(),
      high: numberFromTemperature(item.highTemperature) ?? maxOrNull(hourlyTemperatures),
      low: numberFromTemperature(item.lowTemperature) ?? minOrNull(hourlyTemperatures)
    }
  })
)

const hourlyTemperaturesByDay = computed(() => {
  const groups = new Map<string, number[]>()
  for (const item of hourlyForecasts.value) {
    const dayKey = dayKeyFromTime(item.time)
    const temperature = numberFromTemperature(item.temperature)
    if (!dayKey || temperature === null) continue
    const temperatures = groups.get(dayKey) || []
    temperatures.push(temperature)
    groups.set(dayKey, temperatures)
  }
  return groups
})

function numberFromTemperature(value: string) {
  const matched = value?.match(/-?\d+(\.\d+)?/)
  return matched ? Number(matched[0]) : null
}

function dayKeyFromDate(value: string) {
  const isoDate = value?.match(/\d{4}-\d{2}-\d{2}/)
  if (isoDate) return isoDate[0]
  const slashDate = value?.match(/\d{4}\/\d{2}\/\d{2}/)
  if (slashDate) return slashDate[0].replaceAll('/', '-')
  return ''
}

function dayKeyFromTime(value: string) {
  const matched = value?.match(/(\d{4})[/-](\d{2})[/-](\d{2})[ T]\d{2}:\d{2}/)
  return matched ? `${matched[1]}-${matched[2]}-${matched[3]}` : ''
}

function maxOrNull(values: number[]) {
  return values.length ? Math.max(...values) : null
}

function minOrNull(values: number[]) {
  return values.length ? Math.min(...values) : null
}

function attractionTypeLabel(value: string) {
  return (value || '风景名胜').split(';').filter(Boolean).slice(-1)[0] || '风景名胜'
}

function attractionPhoto(attraction: Attraction) {
  return attraction.photos?.find((photo) => photo.url)?.url || ''
}

function attractionAddress(attraction: Attraction) {
  return attraction.address || [attraction.pname, attraction.cityname, attraction.adname].filter(Boolean).join('') || '暂无地址'
}

function parseGeoJson(resource: MapResourceResponse) {
  const geoJson = JSON.parse(resource.geoJson)
  geoJson.features = (geoJson.features || []).filter((feature: { properties?: { name?: string } }) => feature.properties?.name)
  mapData.value = geoJson.features.map((feature: { properties: { name: string } }, index: number) => ({
    name: feature.properties.name,
    value: index + 1
  }))
  return geoJson
}

function selectedMapFeatureName() {
  if (currentMapLevel.value === 'country' && selectedProvince.value) return selectedProvince.value.name
  if (currentMapLevel.value === 'province' && selectedCity.value) {
    const cityName = normalizeName(selectedCity.value.displayName)
    return mapData.value.find((item) => {
      const featureName = normalizeName(item.name)
      return featureName === cityName || featureName.includes(cityName) || cityName.includes(featureName)
    })?.name
  }
  return ''
}

function mapOption(mapName: string, title: string): EChartsOption {
  const selectedName = selectedMapFeatureName()
  return {
    tooltip: { trigger: 'item', formatter: '{b}' },
    series: [
      {
        name: title,
        type: 'map',
        map: mapName,
        data: mapData.value.map((item) => ({ ...item, selected: item.name === selectedName })),
        roam: true,
        selectedMode: 'single',
        zoom: currentMapLevel.value === 'country' ? 1.15 : 1.04,
        label: { show: true, color: '#244f66', fontSize: currentMapLevel.value === 'country' ? 10 : 12 },
        itemStyle: { areaColor: '#e3f2ff', borderColor: '#86bfff', borderWidth: 1 },
        emphasis: {
          label: { color: '#073d71', fontWeight: 700 },
          itemStyle: { areaColor: '#8ed3f4', shadowBlur: 12, shadowColor: 'rgba(24, 89, 135, 0.2)' }
        },
        select: {
          label: { color: '#fff', fontWeight: 700 },
          itemStyle: { areaColor: '#0d6fa8', borderColor: '#064b7e' }
        }
      }
    ]
  }
}

function ensureCharts() {
  if (mapChartRef.value && !mapChart.value) {
    mapChart.value = echarts.init(mapChartRef.value)
    mapChart.value.on('click', (params) => {
      const name = String(params.name || '')
      if (currentMapLevel.value === 'country') {
        const province = matchProvince(name)
        if (province) void loadProvince(province)
        return
      }
      const city = matchCity(name)
      if (city) {
        void chooseCity(city)
      } else {
        weatherError.value = `未找到与 "${name}" 匹配的城市`
      }
    })
  }
  if (trendChartRef.value && !trendChart.value) {
    trendChart.value = echarts.init(trendChartRef.value)
  }
}

async function loadInitialData() {
  mapLoading.value = true
  serviceError.value = ''
  try {
    const [provinceList, chinaMap] = await Promise.all([loadProvinces(), loadChinaMap()])
    provinces.value = provinceList
    registerAndRenderMap(chinaMap, 'china', '中国地图', 'country')
    await refreshDashboard()
    const queryCity = typeof route.query.city === 'string' ? route.query.city : ''
    if (queryCity) {
      await openCityByCode(queryCity)
    } else {
      await loadDefaultCity()
    }
  } catch (error) {
    serviceError.value = error instanceof Error ? error.message : '数据加载失败'
  } finally {
    mapLoading.value = false
  }
}

async function loadDefaultCity() {
  const defaultCity = dashboard.value?.favorites.find((favorite) => favorite.city)?.city
  if (defaultCity?.provinceCode) {
    await openCityByCode(defaultCity.code)
    return
  }
  const beijing = provinces.value.find((item) => normalizeName(item.name) === '北京')
  if (beijing) {
    await loadProvince(beijing)
    const city = cities.value.find((item) => item.displayName === '北京') || cities.value[0]
    if (city) await chooseCity(city)
  }
}

async function openCityByCode(cityCode: string) {
  const city = await loadCity(cityCode)
  const province = provinces.value.find((item) => item.code === city.provinceCode)
  if (!province) return
  await loadProvince(province)
  const matchedCity = cities.value.find((item) => item.code === city.code) || city
  await chooseCity(matchedCity)
}

async function loadProvince(province: Province) {
  const requestId = ++mapRequestId
  mapLoading.value = true
  mapError.value = ''
  weatherError.value = ''
  clearWeather()
  selectedProvince.value = province
  selectedProvinceCode.value = province.code
  selectedCity.value = null
  selectedCityCode.value = ''

  try {
    const resource = await loadProvinceMap(province.code)
    if (requestId !== mapRequestId) return
    cities.value = resource.cities.map(normalizeCity)
    registerAndRenderMap(resource, `province-${province.code}`, `${province.name}地图`, 'province')
  } catch (error) {
    if (requestId !== mapRequestId) return
    mapError.value = error instanceof Error ? error.message : '地图服务不可用'
  } finally {
    if (requestId === mapRequestId) mapLoading.value = false
  }
}

async function backToChina() {
  const requestId = ++mapRequestId
  mapLoading.value = true
  selectedProvince.value = null
  selectedProvinceCode.value = ''
  selectedCity.value = null
  selectedCityCode.value = ''
  cities.value = []
  clearWeather()
  weatherError.value = ''
  mapError.value = ''
  await router.replace({ path: '/', query: {} })

  try {
    const resource = await loadChinaMap()
    if (requestId !== mapRequestId) return
    registerAndRenderMap(resource, 'china', '中国地图', 'country')
  } catch (error) {
    if (requestId !== mapRequestId) return
    mapError.value = error instanceof Error ? error.message : '中国地图服务不可用'
  } finally {
    if (requestId === mapRequestId) mapLoading.value = false
  }
}

function registerAndRenderMap(resource: MapResourceResponse, mapName: string, title: string, level: 'country' | 'province') {
  const geoJson = parseGeoJson(resource)
  echarts.registerMap(mapName, geoJson)
  currentMapName.value = mapName
  currentMapLevel.value = level
  currentMapTitle.value = title
  renderMap()
}

function renderMap() {
  mapChart.value?.setOption(mapOption(currentMapName.value, currentMapTitle.value), true)
  const selectedName = selectedMapFeatureName()
  if (selectedName) {
    mapChart.value?.dispatchAction({ type: 'select', name: selectedName })
  }
}

async function onProvinceSelect() {
  const province = provinces.value.find((item) => item.code === selectedProvinceCode.value)
  if (province) await loadProvince(province)
}

async function onCitySelect() {
  const city = cities.value.find((item) => item.code === selectedCityCode.value)
  if (city) await chooseCity(city)
}

async function chooseCity(city: NormalizedCity) {
  const requestId = ++weatherRequestId
  selectedCity.value = city
  selectedCityCode.value = city.code
  renderMap()
  clearWeather()
  weatherLoading.value = true
  weatherError.value = ''
  await router.replace({ path: '/', query: { city: city.code, ...(highlightedCommentId.value ? { comment: String(highlightedCommentId.value) } : {}) } })

  try {
    const result = await loadWeather(city)
    if (requestId !== weatherRequestId) return
    weather.value = result.weather
    hourlyForecasts.value = result.hourlyForecasts
    dailyForecasts.value = result.dailyForecasts
    attractions.value = result.attractions

    comments.value = result.comments
    await nextTick()
    renderTrendChart()
    scrollToCommentFromQuery()
  } catch (error) {
    if (requestId !== weatherRequestId) return
    weatherError.value = error instanceof Error ? error.message : '天气服务不可用'
  } finally {
    if (requestId === weatherRequestId) weatherLoading.value = false
  }
}

function clearWeather() {
  weather.value = null
  hourlyForecasts.value = []
  dailyForecasts.value = []
  attractions.value = []
  comments.value = []
  renderTrendChart()
}

async function refreshDashboard() {
  user.value = getStoredUser()
  if (!user.value) return
  try {
    dashboard.value = await loadDashboard()
  } catch {
    dashboard.value = null
  }
}

async function toggleFavorite() {
  if (!selectedCity.value || !user.value) {
    await router.push('/login')
    return
  }
  favoriteLoading.value = true
  try {
    if (selectedCityFavorited.value) {
      await removeFavorite(selectedCity.value.code)
    } else {
      await addFavorite(selectedCity.value.code, 0)
    }
    await refreshDashboard()
  } catch (error) {
    weatherError.value = error instanceof Error ? error.message : '收藏操作失败'
  } finally {
    favoriteLoading.value = false
  }
}

async function submitComment(parentId?: number) {
  if (!selectedCity.value) return
  if (!user.value) {
    await router.push('/login')
    return
  }
  const content = readCommentContent(parentId)
  if (!content) return
  try {
    const saved = await addComment(selectedCity.value.code, content, parentId)
    highlightedCommentId.value = saved.id
    if (parentId) {
      replyDrafts[parentId] = ''
      activeReplyId.value = null
    } else {
      commentText.value = ''
      rootComposerOpen.value = false
    }
    await chooseCity(selectedCity.value)
  } catch (error) {
    weatherError.value = error instanceof Error ? error.message : '评论提交失败'
  }
}

function openRootComposer() {
  if (!selectedCity.value) return
  rootComposerOpen.value = !rootComposerOpen.value
  if (rootComposerOpen.value) {
    void nextTick(() => (document.querySelector('[data-comment-input="root"]') as HTMLTextAreaElement | null)?.focus())
  }
}

function toggleReplyComposer(commentId: number) {
  activeReplyId.value = activeReplyId.value === commentId ? null : commentId
  if (activeReplyId.value === commentId) {
    void nextTick(() => (document.querySelector(`[data-reply-input="${commentId}"]`) as HTMLInputElement | null)?.focus())
  }
}

function commentAvatarLabel(username: string) {
  return (username || '?').trim().slice(0, 1).toUpperCase()
}

function commentAvatarTone(username: string) {
  let total = 0
  for (const char of username || '') total += char.charCodeAt(0)
  return `tone-${(total % 5) + 1}`
}

function readCommentContent(parentId?: number) {
  const draft = parentId ? replyDrafts[parentId]?.trim() : commentText.value.trim()
  if (draft) return draft
  const selector = parentId ? `[data-reply-input="${parentId}"]` : '[data-comment-input="root"]'
  return ((document.querySelector(selector) as HTMLInputElement | HTMLTextAreaElement | null)?.value || '').trim()
}

function matchProvince(name: string) {
  const normalized = normalizeName(name)
  return provinces.value.find((province) => normalizeName(province.name) === normalized)
}

function matchCity(name: string) {
  const normalized = normalizeName(name)
  const matched = cities.value.find((city) => {
    const cityName = normalizeName(city.displayName)
    return cityName === normalized || normalized.includes(cityName) || cityName.includes(normalized)
  })
  if (matched) return matched
  if (selectedProvince.value && normalizeName(selectedProvince.value.name) === normalized) return cities.value[0]
  return undefined
}

function normalizeName(name: string) {
  return name.replace(/特别行政区|壮族自治区|回族自治区|维吾尔自治区|自治区|省|市|地区|盟|县/g, '').trim()
}

function renderTrendChart() {
  if (trendChartRef.value && !trendChart.value) trendChart.value = echarts.init(trendChartRef.value)
  if (!trendChart.value) return
  if (!dailyChartData.value.length) {
    trendChart.value.clear()
    return
  }
  trendChart.value.setOption(
    {
      grid: { left: 46, right: 24, top: 36, bottom: 38 },
      tooltip: { trigger: 'axis' },
      legend: { top: 0, data: ['最高温度', '最低温度'] },
      xAxis: { type: 'category', data: dailyChartData.value.map((item) => item.label), axisLabel: { color: '#58708e' } },
      yAxis: { type: 'value', axisLabel: { formatter: '{value}°C', color: '#58708e' }, splitLine: { lineStyle: { color: '#dbeaf5' } } },
      series: [
        { name: '最高温度', type: 'line', smooth: true, connectNulls: true, symbolSize: 8, data: dailyChartData.value.map((item) => item.high), lineStyle: { width: 3, color: '#e49b18' }, itemStyle: { color: '#e49b18' }, areaStyle: { color: 'rgba(228,155,24,0.12)' } },
        { name: '最低温度', type: 'line', smooth: true, connectNulls: true, symbolSize: 8, data: dailyChartData.value.map((item) => item.low), lineStyle: { width: 3, color: '#1479b8' }, itemStyle: { color: '#1479b8' }, areaStyle: { color: 'rgba(20,121,184,0.1)' } }
      ]
    },
    true
  )
}

function scrollToCommentFromQuery() {
  const commentId = highlightedCommentId.value || Number(route.query.comment || 0)
  if (!commentId) return
  highlightedCommentId.value = commentId
  void nextTick(() => {
    document.querySelector(`[data-comment-id="${commentId}"]`)?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  })
}

function resizeCharts() {
  mapChart.value?.resize()
  trendChart.value?.resize()
}

function handlePanelClick(event: Event) {
  const target = event.target as HTMLElement | null
  const button = target?.closest<HTMLButtonElement>('button[data-action]')
  if (!button) return
  const action = button.dataset.action
  if (action === 'favorite') {
    void toggleFavorite()
  } else if (action === 'open-root-comment') {
    openRootComposer()
  } else if (action === 'reply-toggle') {
    toggleReplyComposer(Number(button.dataset.parentId))
  } else if (action === 'comment-root') {
    void submitComment()
  } else if (action === 'reply') {
    void submitComment(Number(button.dataset.parentId))
  }
}

function formatDate(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}

watch(dailyForecasts, () => {
  void nextTick(renderTrendChart)
})

onMounted(() => {
  ensureCharts()
  window.addEventListener('resize', resizeCharts)
  window.addEventListener('weather-auth-changed', refreshDashboard)
  pageRootRef.value?.addEventListener('click', handlePanelClick)
  void loadInitialData()
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeCharts)
  window.removeEventListener('weather-auth-changed', refreshDashboard)
  pageRootRef.value?.removeEventListener('click', handlePanelClick)
  mapChart.value?.dispose()
  trendChart.value?.dispose()
})
</script>

<template>
  <main ref="pageRootRef" class="map-page">
    <section class="panel map-panel">
      <div class="control-bar">
        <button class="back-btn" type="button" :disabled="currentMapLevel === 'country'" @click="backToChina">返回中国地图</button>
        <label>
          省份
          <select v-model="selectedProvinceCode" @change="onProvinceSelect">
            <option value="">请选择省份</option>
            <option v-for="province in provinces" :key="province.code" :value="province.code">{{ province.name }}</option>
          </select>
        </label>
        <label>
          城市
          <select v-model="selectedCityCode" :disabled="!cities.length" @change="onCitySelect">
            <option value="">请选择城市</option>
            <option v-for="city in cities" :key="city.code" :value="city.code">{{ city.displayName }}</option>
          </select>
        </label>
        <div class="status-pill">{{ currentMapTitle }}</div>
      </div>
      <div class="map-wrap">
        <div v-if="mapLoading" class="map-state">地图加载中...</div>
        <div v-else-if="serviceError || mapError" class="map-state error">{{ serviceError || mapError }}</div>
        <div ref="mapChartRef" class="map-canvas" aria-label="地图选择器"></div>
      </div>
    </section>

    <section class="weather-stage">
      <div class="weather-blue">
        <div class="weather-head">
          <span>{{ weatherStatus }}</span>
          <button type="button" data-action="favorite" :disabled="favoriteLoading || !selectedCity">
            {{ selectedCityFavorited ? '取消收藏' : '收藏城市' }}
          </button>
        </div>
        <div v-if="weatherLoading" class="weather-empty">天气数据加载中...</div>
        <div v-else-if="weatherError" class="weather-empty">{{ weatherError }}</div>
        <div v-else-if="weather && selectedCity" class="weather-content">
          <div class="weather-orbit">
            <div class="weather-icon">{{ weather.icon }}</div>
            <h2>{{ selectedCity.displayName }}</h2>
            <strong>{{ weather.temperature }}°C</strong>
            <p>{{ weather.text }} {{ weather.windDirection }} {{ weather.windPower }}</p>
          </div>
          <div class="weather-metrics">
            <div><span>降水量</span><b>{{ weather.precipitation || hourlyForecasts[0]?.precipitation || '--' }}</b></div>
            <div><span>相对湿度</span><b>{{ weather.humidity }}%</b></div>
            <div><span>体感温度</span><b>{{ weather.feelsLike }}°C</b></div>
            <div><span>空气质量</span><b>{{ weather.aqi }}</b></div>
          </div>
          <div class="daily-board">
            <article v-for="day in dailyForecasts.slice(0, 7)" :key="`${day.date}-${day.week}`">
              <h3>{{ day.date }}</h3>
              <p>{{ day.week }}</p>
              <b>{{ day.highTemperature }}</b>
              <span>{{ day.lowTemperature }}</span>
              <small>{{ day.dayWeather }} / {{ day.nightWeather }}</small>
            </article>
          </div>
        </div>
        <div v-else class="weather-empty">请选择省份和城市</div>
      </div>
    </section>

    <section class="panel hourly-panel">
      <div class="section-head">
        <h2>未来 48 小时预报</h2>
      </div>
      <HourlyForecastMatrix v-if="hourlyForecasts.length" :forecasts="hourlyForecasts" />
      <div v-else class="empty-state">选择城市后显示 48 小时预报</div>
    </section>

    <section class="panel trend-panel">
      <div class="section-head">
        <h2>未来 7 天天气趋势</h2>
      </div>
      <div class="trend-shell">
        <div ref="trendChartRef" class="trend-chart"></div>
        <div v-if="!dailyForecasts.length" class="empty-state trend-empty">选择城市后显示天气趋势</div>
      </div>
    </section>

    <section class="panel attractions-panel">
      <div class="section-head">
        <div>
          <h2>周边景点</h2>
          <span>{{ selectedCity?.displayName || '未选择城市' }}</span>
        </div>
      </div>
      <div v-if="attractions.length" class="attraction-grid">
        <article v-for="item in attractions" :key="item.id || `${item.name}-${item.adcode}`" class="attraction-card">
          <div class="attraction-media">
            <img v-if="attractionPhoto(item)" :src="attractionPhoto(item)" :alt="item.name" loading="lazy" />
            <div v-else class="attraction-fallback" aria-hidden="true">景</div>
            <span v-if="item.rating" class="rating-badge">评分 {{ item.rating }}</span>
          </div>
          <div class="attraction-body">
            <div class="attraction-title">
              <h3>{{ item.name }}</h3>
              <span>{{ attractionTypeLabel(item.type) }}</span>
            </div>
            <p>{{ attractionAddress(item) }}</p>
            <div class="attraction-meta">
              <span>{{ item.adname || item.cityname || '--' }}</span>
              <span>{{ item.tel || '暂无电话' }}</span>
            </div>
          </div>
        </article>
      </div>
      <div v-else class="empty-state">选择城市后显示周边景点</div>
    </section>

    <section class="panel comments-panel">
      <div class="section-head comment-section-head">
        <div>
          <h2>城市评论</h2>
          <span>{{ selectedCity?.displayName || '未选择城市' }}</span>
        </div>
        <button class="icon-action" type="button" data-action="open-root-comment" :disabled="!selectedCity" :aria-label="rootComposerOpen ? '收起评论输入框' : '写评论'">
          <span aria-hidden="true">{{ rootComposerOpen ? '×' : '✎' }}</span>
        </button>
      </div>
      <form v-if="rootComposerOpen" class="comment-form composer-card" @submit.prevent="submitComment()">
        <textarea data-comment-input="root" v-model.trim="commentText" maxlength="500" :disabled="!selectedCity" placeholder="写下你的观察"></textarea>
        <button class="icon-action send-action" type="button" data-action="comment-root" :disabled="!selectedCity || !commentText.trim()" aria-label="发布评论">
          <span aria-hidden="true">➤</span>
        </button>
      </form>
      <div v-if="commentThreads.length" class="comment-list">
        <article v-for="thread in commentThreads" :key="thread.id" class="comment-item" :class="{ active: highlightedCommentId === thread.id }" :data-comment-id="thread.id">
          <div class="comment-main">
            <div class="comment-avatar" :class="commentAvatarTone(thread.username)">{{ commentAvatarLabel(thread.username) }}</div>
            <div class="comment-body">
              <div class="comment-head">
                <b>{{ thread.username }}</b>
                <span>{{ formatDate(thread.createdAt) }}</span>
              </div>
              <p>{{ thread.content }}</p>
              <div class="comment-tools">
                <button class="icon-action ghost-action" type="button" data-action="reply-toggle" :data-parent-id="thread.id" :aria-label="activeReplyId === thread.id ? '收起回复输入框' : '回复评论'">
                  <span aria-hidden="true">{{ activeReplyId === thread.id ? '×' : '↩' }}</span>
                </button>
              </div>
            </div>
          </div>
          <form v-if="activeReplyId === thread.id" class="reply-form composer-card" @submit.prevent="submitComment(thread.id)">
            <input :data-reply-input="thread.id" v-model.trim="replyDrafts[thread.id]" maxlength="500" placeholder="回复这条评论" />
            <button class="icon-action send-action" type="button" data-action="reply" :data-parent-id="thread.id" :disabled="!replyDrafts[thread.id]?.trim()" aria-label="发送回复">
              <span aria-hidden="true">➤</span>
            </button>
          </form>
          <div v-if="thread.replies.length" class="reply-list">
            <div v-for="reply in thread.replies" :key="reply.id" class="reply-item" :class="{ active: highlightedCommentId === reply.id }" :data-comment-id="reply.id">
              <div class="comment-main">
                <div class="comment-avatar small" :class="commentAvatarTone(reply.username)">{{ commentAvatarLabel(reply.username) }}</div>
                <div class="comment-body">
                  <div class="comment-head">
                    <b>{{ reply.username }}</b>
                    <span>{{ formatDate(reply.createdAt) }}</span>
                  </div>
                  <div v-if="reply.replyToUsername" class="reply-target">回复 {{ reply.replyToUsername }}：{{ reply.replyToContent }}</div>
                  <p>{{ reply.content }}</p>
                  <div class="comment-tools">
                    <button class="icon-action ghost-action" type="button" data-action="reply-toggle" :data-parent-id="reply.id" :aria-label="activeReplyId === reply.id ? '收起回复输入框' : '回复评论'">
                      <span aria-hidden="true">{{ activeReplyId === reply.id ? '×' : '↩' }}</span>
                    </button>
                  </div>
                </div>
              </div>
              <form v-if="activeReplyId === reply.id" class="reply-form composer-card" @submit.prevent="submitComment(reply.id)">
                <input :data-reply-input="reply.id" v-model.trim="replyDrafts[reply.id]" maxlength="500" placeholder="继续回复" />
                <button class="icon-action send-action" type="button" data-action="reply" :data-parent-id="reply.id" :disabled="!replyDrafts[reply.id]?.trim()" aria-label="发送回复">
                  <span aria-hidden="true">➤</span>
                </button>
              </form>
            </div>
          </div>
        </article>
      </div>
      <div v-else class="empty-state">暂无评论。</div>
    </section>
  </main>
</template>

<style scoped>
.map-page {
  padding: 24px;
  display: grid;
  grid-template-columns: minmax(0, 1.14fr) minmax(420px, 0.86fr);
  gap: 18px;
}

.panel {
  padding: 18px;
  border: 1px solid rgba(203, 224, 236, 0.96);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 18px 40px rgba(39, 99, 128, 0.1);
}

.hourly-panel,
.trend-panel,
.attractions-panel,
.comments-panel {
  grid-column: 1 / -1;
}

.control-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 14px;
}

.control-bar label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #315d72;
  font-size: 14px;
}

select {
  min-width: 150px;
  height: 36px;
  border: 1px solid #bfd9e9;
  border-radius: 8px;
  background: #fff;
  color: #1f2f46;
  padding: 0 10px;
}

button {
  min-height: 36px;
  border: 0;
  border-radius: 8px;
  padding: 0 12px;
  color: #fff;
  background: #d98b24;
  cursor: pointer;
}

button:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.back-btn {
  background: #1975ad;
}

.status-pill {
  margin-left: auto;
  padding: 8px 12px;
  border-radius: 999px;
  background: #eef8f7;
  color: #126b76;
  font-size: 13px;
}

.map-wrap {
  min-height: 620px;
  position: relative;
  border-radius: 8px;
  border: 1px solid #d5e6f0;
  overflow: hidden;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.62), rgba(255, 255, 255, 0.8)),
    repeating-linear-gradient(90deg, rgba(67, 134, 168, 0.07) 0 1px, transparent 1px 60px),
    repeating-linear-gradient(0deg, rgba(67, 134, 168, 0.07) 0 1px, transparent 1px 60px);
}

.map-canvas {
  width: 100%;
  min-height: 620px;
}

.map-state {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  z-index: 2;
  background: rgba(255, 255, 255, 0.82);
  color: #126b76;
}

.map-state.error {
  color: #b93838;
}

.weather-stage {
  min-width: 0;
}

.weather-blue {
  min-height: 714px;
  padding: 18px;
  border-radius: 8px;
  color: #fff;
  overflow: hidden;
  background:
    linear-gradient(rgba(8, 98, 158, 0.72), rgba(8, 98, 158, 0.86)),
    url('/default-avatar.svg') right 18px top 14px / 90px no-repeat,
    linear-gradient(135deg, #0a70b3, #45b5d8);
  box-shadow: 0 20px 44px rgba(20, 102, 155, 0.2);
}

.weather-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.weather-content {
  display: grid;
  gap: 18px;
}

.weather-orbit {
  min-height: 280px;
  position: relative;
  display: grid;
  align-content: center;
  justify-items: center;
  text-align: center;
}

.weather-orbit::before {
  content: "";
  position: absolute;
  width: min(310px, 90%);
  aspect-ratio: 1;
  border: 3px dotted rgba(255, 255, 255, 0.82);
  border-bottom-color: transparent;
  border-radius: 50%;
}

.weather-icon {
  font-size: 42px;
  z-index: 1;
}

.weather-orbit h2,
.weather-orbit strong,
.weather-orbit p {
  margin: 0;
  z-index: 1;
}

.weather-orbit h2 {
  margin-top: 10px;
  font-size: 26px;
}

.weather-orbit strong {
  margin-top: 14px;
  font-size: 58px;
  font-weight: 300;
}

.weather-orbit p {
  margin-top: 10px;
}

.weather-metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border: 1px solid rgba(255, 255, 255, 0.16);
}

.weather-metrics div {
  padding: 14px 10px;
  text-align: center;
  background: rgba(255, 255, 255, 0.14);
  border-right: 1px solid rgba(255, 255, 255, 0.18);
}

.weather-metrics span {
  display: block;
  font-size: 13px;
  opacity: 0.86;
}

.weather-metrics b {
  display: block;
  margin-top: 8px;
  font-size: 18px;
}

.daily-board {
  display: grid;
  grid-template-columns: repeat(7, minmax(96px, 1fr));
  overflow-x: auto;
}

.daily-board article {
  min-height: 176px;
  padding: 12px 8px;
  text-align: center;
  background: rgba(4, 62, 105, 0.38);
  border-right: 1px solid rgba(255, 255, 255, 0.18);
}

.daily-board h3,
.daily-board p {
  margin: 0 0 8px;
}

.daily-board b,
.daily-board span,
.daily-board small {
  display: block;
  margin-top: 10px;
}

.daily-board b {
  padding: 8px;
  color: #3a2c00;
  background: #f4d95a;
}

.daily-board span {
  padding: 8px;
  color: #244824;
  background: #d9f3bd;
}

.weather-empty,
.empty-state {
  display: grid;
  place-items: center;
  min-height: 120px;
  padding: 20px;
  border-radius: 8px;
  color: #6d8390;
  background: #fbfdff;
  border: 1px dashed #d2e4ee;
}

.weather-empty {
  min-height: 400px;
  color: rgba(255, 255, 255, 0.92);
  background: rgba(255, 255, 255, 0.12);
  border-color: rgba(255, 255, 255, 0.28);
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}

.section-head h2 {
  margin: 0;
  color: #0f5d87;
  font-size: 20px;
}

.trend-shell {
  position: relative;
  min-height: 320px;
}

.trend-chart {
  width: 100%;
  height: 320px;
}

.trend-empty {
  position: absolute;
  inset: 0;
}

.attractions-panel .section-head > div {
  display: grid;
  gap: 4px;
}

.attractions-panel .section-head span {
  color: #6f8794;
  font-size: 13px;
}

.attraction-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.attraction-card {
  min-width: 0;
  overflow: hidden;
  border: 1px solid #d6e7f0;
  border-radius: 8px;
  background: #fff;
  box-shadow: 0 14px 32px rgba(33, 91, 123, 0.1);
}

.attraction-media {
  position: relative;
  height: 142px;
  background:
    linear-gradient(135deg, rgba(12, 109, 150, 0.16), rgba(228, 155, 24, 0.2)),
    #eef7fb;
}

.attraction-media img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.attraction-fallback {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  color: #0f5d87;
  font-size: 40px;
  font-weight: 800;
}

.rating-badge {
  position: absolute;
  right: 10px;
  bottom: 10px;
  padding: 5px 8px;
  border-radius: 999px;
  color: #4c3400;
  background: #f4d95a;
  box-shadow: 0 6px 14px rgba(63, 65, 22, 0.16);
  font-size: 12px;
  font-weight: 800;
}

.attraction-body {
  display: grid;
  gap: 10px;
  padding: 12px;
}

.attraction-title {
  display: grid;
  gap: 6px;
}

.attraction-title h3 {
  margin: 0;
  color: #173f58;
  font-size: 16px;
  line-height: 1.35;
}

.attraction-title span {
  width: fit-content;
  max-width: 100%;
  padding: 4px 7px;
  border-radius: 999px;
  color: #126b76;
  background: #eef8f7;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attraction-body p {
  min-height: 42px;
  margin: 0;
  color: #627887;
  font-size: 13px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.attraction-meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  padding-top: 8px;
  border-top: 1px solid #edf3f7;
  color: #7f919b;
  font-size: 12px;
}

.attraction-meta span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.comment-section-head {
  align-items: flex-start;
}

.comment-section-head > div {
  display: grid;
  gap: 4px;
}

.icon-action {
  width: 38px;
  height: 38px;
  min-height: 38px;
  display: inline-grid;
  place-items: center;
  border-radius: 999px;
  padding: 0;
  color: #fff;
  background: #1975ad;
  box-shadow: 0 10px 20px rgba(25, 117, 173, 0.22);
}

.send-action {
  align-self: stretch;
  background: #d98b24;
  box-shadow: 0 10px 18px rgba(217, 139, 36, 0.18);
}

.ghost-action {
  width: 32px;
  height: 32px;
  min-height: 32px;
  color: #1975ad;
  background: #eef8ff;
  box-shadow: none;
}

.composer-card {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 10px;
  padding: 10px;
  border: 1px solid #d8eaf3;
  border-radius: 8px;
  background: #f8fcff;
}

.comment-form {
  margin-bottom: 14px;
}

textarea,
input {
  border: 1px solid #cfe1ec;
  border-radius: 8px;
  color: #1f2f46;
  background: #fff;
}

textarea {
  min-height: 86px;
  resize: vertical;
  padding: 10px 12px;
}

input {
  height: 38px;
  padding: 0 10px;
}

.comment-list {
  display: grid;
  gap: 12px;
}

.comment-item,
.reply-item {
  padding: 14px;
  border: 1px solid #d5e6f0;
  border-radius: 8px;
  background: linear-gradient(180deg, #fff, #fbfdff);
}

.comment-item.active,
.reply-item.active {
  border-color: #d98b24;
  box-shadow: 0 0 0 3px rgba(217, 139, 36, 0.18);
}

.comment-main {
  display: grid;
  grid-template-columns: 44px 1fr;
  gap: 12px;
  align-items: flex-start;
}

.comment-avatar {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  color: #fff;
  font-weight: 800;
  letter-spacing: 0;
}

.comment-avatar.small {
  width: 34px;
  height: 34px;
  font-size: 13px;
}

.tone-1 { background: linear-gradient(135deg, #1975ad, #55b7d4); }
.tone-2 { background: linear-gradient(135deg, #126b76, #6fc5b8); }
.tone-3 { background: linear-gradient(135deg, #d98b24, #f1c05b); }
.tone-4 { background: linear-gradient(135deg, #7b6bb8, #a89be0); }
.tone-5 { background: linear-gradient(135deg, #c4564a, #ef9a85); }

.comment-body {
  min-width: 0;
}

.comment-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: #25475a;
}

.comment-head span {
  color: #8798a3;
  font-size: 12px;
}

.comment-item p,
.reply-item p {
  margin: 8px 0 0;
  color: #536a78;
  line-height: 1.65;
}

.comment-tools {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}

.reply-form {
  margin-top: 12px;
  margin-left: 56px;
}

.reply-list {
  margin-top: 12px;
  margin-left: 56px;
  padding-left: 16px;
  border-left: 3px solid #d8ecf4;
  display: grid;
  gap: 10px;
}

.reply-list .comment-main {
  grid-template-columns: 34px 1fr;
}

.reply-target {
  margin-top: 8px;
  padding: 8px 10px;
  border-radius: 8px;
  color: #59717f;
  background: #f1f8fb;
  font-size: 13px;
}

@media (max-width: 1180px) {
  .map-page {
    grid-template-columns: 1fr;
  }

  .weather-blue {
    min-height: auto;
  }

  .attraction-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .map-page {
    padding: 14px;
  }

  .control-bar,
  .control-bar label,
  .comment-form,
  .reply-form {
    align-items: stretch;
    grid-template-columns: 1fr;
    flex-direction: column;
  }

  .control-bar > *,
  select {
    width: 100%;
  }

  .map-wrap,
  .map-canvas {
    min-height: 500px;
  }

  .weather-metrics {
    grid-template-columns: repeat(2, 1fr);
  }

  .attraction-grid {
    grid-template-columns: 1fr;
  }

  .comment-main {
    grid-template-columns: 38px 1fr;
  }

  .reply-form,
  .reply-list {
    margin-left: 0;
  }

  .composer-card {
    grid-template-columns: 1fr auto;
  }
}
</style>
