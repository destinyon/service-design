import axios from 'axios'
import type { AxiosError } from 'axios'
import type {
  ApiResponse,
  Attraction,
  City,
  Comment,
  DailyForecast,
  Favorite,
  HourlyForecast,
  LoginResponse,
  MapResourceResponse,
  NormalizedCity,
  Province,
  UserDashboard,
  WeatherBundle,
  WeatherNow
} from '../types/weather'

const TOKEN_KEY = 'weather-manor-token'
const USER_KEY = 'weather-manor-user'

export class ServiceError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'ServiceError'
  }
}

export const api = axios.create()

api.interceptors.request.use((config) => {
  const token = getToken()
  const url = typeof config.url === 'string' ? config.url : ''
  if (token && !url.startsWith('/api/auth/')) {
    if (typeof config.headers.set === 'function') {
      config.headers.set('Authorization', `Bearer ${token}`)
    } else {
      config.headers.Authorization = `Bearer ${token}`
    }
  }
  return config
})

function unwrap<T>(payload: ApiResponse<T> | T, emptyMessage: string): T {
  if (payload && typeof payload === 'object' && 'data' in payload) {
    const response = payload as ApiResponse<T>
    if (response.code >= 400 || response.data === null || response.data === undefined) {
      throw new ServiceError(response.msg || emptyMessage)
    }
    return response.data
  }
  return payload as T
}

function toServiceError(error: unknown, defaultMessage: string): ServiceError {
  if (error instanceof ServiceError) return error
  const axiosError = error as AxiosError<ApiResponse<unknown>>
  const message = axiosError.response?.data?.msg || axiosError.message || defaultMessage
  return new ServiceError(message)
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function getStoredUser() {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as Pick<LoginResponse, 'username' | 'displayName' | 'avatarUrl' | 'role'>
  } catch {
    clearSession()
    return null
  }
}

export function setSession(response: LoginResponse) {
  localStorage.setItem(TOKEN_KEY, response.token)
  localStorage.setItem(USER_KEY, JSON.stringify({
    username: response.username,
    displayName: response.displayName,
    avatarUrl: response.avatarUrl,
    role: response.role
  }))
  window.dispatchEvent(new CustomEvent('weather-auth-changed'))
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  window.dispatchEvent(new CustomEvent('weather-auth-changed'))
}

export function normalizeCity(city: City): NormalizedCity {
  return {
    ...city,
    displayName: city.cityName || city.name || city.code
  }
}

export async function login(username: string, password: string): Promise<LoginResponse> {
  try {
    const response = await api.post<ApiResponse<LoginResponse>>('/api/auth/login', { username, password })
    const session = unwrap(response.data, '登录服务返回为空')
    setSession(session)
    return session
  } catch (error) {
    throw toServiceError(error, '登录失败')
  }
}

export async function register(username: string, password: string, email: string): Promise<LoginResponse> {
  try {
    const response = await api.post<ApiResponse<LoginResponse>>('/api/auth/register', { username, password, email })
    const session = unwrap(response.data, '注册服务返回为空')
    setSession(session)
    return session
  } catch (error) {
    throw toServiceError(error, '注册失败')
  }
}

export async function loadDashboard(): Promise<UserDashboard> {
  try {
    const response = await api.get<ApiResponse<UserDashboard>>('/api/users/me')
    return unwrap(response.data, '个人主页为空')
  } catch (error) {
    throw toServiceError(error, '个人主页服务不可用')
  }
}

export async function updateProfile(displayName: string, email: string) {
  try {
    const response = await api.put<ApiResponse<UserDashboard['profile']>>('/api/users/me/profile', { displayName, email })
    return unwrap(response.data, '保存个人信息失败')
  } catch (error) {
    throw toServiceError(error, '保存个人信息失败')
  }
}

export async function uploadAvatar(file: File) {
  try {
    const form = new FormData()
    form.append('file', file)
    const response = await api.post<ApiResponse<UserDashboard['profile']>>('/api/users/me/avatar', form)
    return unwrap(response.data, '头像上传失败')
  } catch (error) {
    throw toServiceError(error, '头像上传失败')
  }
}

export async function changePassword(oldPassword: string, newPassword: string): Promise<void> {
  try {
    await api.put('/api/users/me/password', { oldPassword, newPassword })
  } catch (error) {
    throw toServiceError(error, '修改密码失败')
  }
}

export async function addFavorite(cityCode: string, priority = 0): Promise<Favorite> {
  try {
    const response = await api.post<ApiResponse<Favorite>>('/api/users/me/favorites', { cityCode, priority })
    return unwrap(response.data, '收藏失败')
  } catch (error) {
    throw toServiceError(error, '收藏失败')
  }
}

export async function removeFavorite(cityCode: string): Promise<void> {
  try {
    await api.delete(`/api/users/me/favorites/${cityCode}`)
  } catch (error) {
    throw toServiceError(error, '取消收藏失败')
  }
}

export async function updateFavoritePriority(cityCode: string, priority: number): Promise<Favorite> {
  try {
    const response = await api.put<ApiResponse<Favorite>>(`/api/users/me/favorites/${cityCode}/priority`, { priority })
    return unwrap(response.data, '更新优先级失败')
  } catch (error) {
    throw toServiceError(error, '更新优先级失败')
  }
}

export async function addComment(cityCode: string, content: string, parentId?: number | null): Promise<Comment> {
  try {
    const response = await api.post<ApiResponse<Comment>>(`/api/weather/cities/${cityCode}/comments`, { content, parentId })
    return unwrap(response.data, '评论失败')
  } catch (error) {
    throw toServiceError(error, '评论失败')
  }
}

export async function loadProvinces(): Promise<Province[]> {
  try {
    const response = await api.get<ApiResponse<Province[]> | Province[]>('/api/provinces')
    const provinces = unwrap(response.data, '省份服务返回为空')
    if (!Array.isArray(provinces) || !provinces.length) {
      throw new ServiceError('省份服务返回为空')
    }
    return provinces
  } catch (error) {
    throw toServiceError(error, '省份服务不可用')
  }
}

export async function loadCities(provinceCode: string): Promise<NormalizedCity[]> {
  try {
    const response = await api.get<ApiResponse<City[]> | City[]>('/api/cities', { params: { provinceCode } })
    return unwrap(response.data, '城市服务返回为空').map(normalizeCity)
  } catch (error) {
    throw toServiceError(error, '城市服务不可用')
  }
}

export async function loadCity(cityCode: string): Promise<NormalizedCity> {
  try {
    const response = await api.get<ApiResponse<City> | City>(`/api/cities/${cityCode}`)
    return normalizeCity(unwrap(response.data, '城市服务返回为空'))
  } catch (error) {
    throw toServiceError(error, '城市服务不可用')
  }
}

export async function loadChinaMap(): Promise<MapResourceResponse> {
  try {
    const response = await api.get<ApiResponse<MapResourceResponse> | MapResourceResponse>('/api/maps/china')
    return unwrap(response.data, '中国地图服务返回为空')
  } catch (error) {
    throw toServiceError(error, '中国地图服务不可用')
  }
}

export async function loadProvinceMap(provinceCode: string): Promise<MapResourceResponse> {
  try {
    const response = await api.get<ApiResponse<MapResourceResponse> | MapResourceResponse>(`/api/maps/provinces/${provinceCode}`)
    return unwrap(response.data, '省内地图服务返回为空')
  } catch (error) {
    throw toServiceError(error, '省内地图服务不可用')
  }
}

export async function loadWeather(city: NormalizedCity): Promise<{
  weather: WeatherNow
  hourlyForecasts: HourlyForecast[]
  dailyForecasts: DailyForecast[]
  attractions: Attraction[]
  comments: Comment[]
}> {
  try {
    const response = await api.get<ApiResponse<WeatherBundle> | WeatherBundle>(`/api/weather/cities/${city.code}`)
    const bundle = unwrap(response.data, '天气服务返回为空')
    const live = bundle.weather?.live
    if (!live) {
      throw new ServiceError('天气服务未返回实时天气数据')
    }
    const hourlyForecasts = requireForecastArray(bundle.hourlyForecasts, 16, '天气服务未返回完整的未来48小时预报')
    const dailyForecasts = requireForecastArray(bundle.dailyForecasts, 7, '天气服务未返回完整的未来7天预报')

    const temperature = live.temperature || '--'
    return {
      weather: {
        icon: iconForWeather(live.weather),
        text: live.weather || '未知',
        temperature,
        feelsLike: live.feelsLike || temperature,
        humidity: live.humidity || '--',
        precipitation: live.precipitation,
        aqi: '-',
        windDirection: live.windDirection || '风向未知',
        windPower: live.windPower || '--',
        reportTime: live.reportTime || '--',
        source: bundle.weather?.source || '后端天气服务',
        message: bundle.weather?.message || bundle.message
      },
      hourlyForecasts,
      dailyForecasts,
      attractions: Array.isArray(bundle.attractions) ? bundle.attractions.slice(0, 12) : [],
      comments: Array.isArray(bundle.comments) ? bundle.comments : []
    }
  } catch (error) {
    throw toServiceError(error, `${city.displayName} 天气服务暂不可用`)
  }
}

function requireForecastArray<T>(value: T[] | undefined, minLength: number, message: string): T[] {
  if (!Array.isArray(value) || value.length < minLength) {
    throw new ServiceError(message)
  }
  return value
}

function iconForWeather(text?: string): string {
  if (!text || text === '--') return '☁'
  if (text.includes('晴')) return '☀'
  if (text.includes('雨')) return '☔'
  if (text.includes('雪')) return '❄'
  if (text.includes('云')) return '☁'
  return '☁'
}
