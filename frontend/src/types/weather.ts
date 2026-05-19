export interface ApiResponse<T> {
  code: number
  msg: string
  data: T
}

export interface Province {
  code: string
  name: string
  url?: string
}

export interface City {
  code: string
  provinceCode?: string
  provinceName?: string
  cityName?: string
  adcode?: string
  name?: string
  url?: string
  summary?: string
}

export interface NormalizedCity extends City {
  displayName: string
}

export interface MapResourceResponse {
  scopeCode: string
  scopeName: string
  level: 'country' | 'province'
  sourceAdcode: string
  sourceUrl: string
  geoJson: string
  updatedAt: string
  cities: City[]
}

export interface WeatherNow {
  icon: string
  text: string
  temperature: string
  feelsLike: string
  humidity: string
  precipitation?: string
  aqi: string
  windDirection: string
  windPower: string
  reportTime: string
  source: string
  message?: string
}

export interface AuthUser {
  username: string
  displayName?: string
  avatarUrl?: string | null
  role: string
}

export interface LoginResponse extends AuthUser {
  token: string
}

export interface Favorite {
  id: number
  userId: number
  cityCode: string
  priority: number
  createdAt: string
}

export interface Comment {
  id: number
  userId: number
  username: string
  avatarUrl?: string | null
  cityCode: string
  parentId?: number | null
  replyToId?: number | null
  replyToUsername?: string | null
  replyToContent?: string | null
  content: string
  createdAt: string
}

export interface CommentThread extends Comment {
  replies: Comment[]
}

export interface UserProfile {
  id: number
  username: string
  displayName: string
  email: string
  avatarUrl?: string | null
  role: string
  createdAt: string
}

export interface FavoriteCity {
  favoriteId: number
  city: City | null
  priority: number
  createdAt: string
}

export interface UserDashboard {
  profile: UserProfile
  favorites: FavoriteCity[]
  comments: Comment[]
}

export interface HourlyForecast {
  time: string
  iconUrl?: string
  precipitation: string
  temperature: string
  windSpeed: string
  windDirection: string
  humidity: string
}

export interface DailyForecast {
  date: string
  week: string
  dayWeather: string
  nightWeather: string
  dayWindDirection: string
  nightWindDirection: string
  dayWindPower: string
  nightWindPower: string
  highTemperature: string
  lowTemperature: string
}

export interface AttractionPhoto {
  title: string
  url: string
}

export interface Attraction {
  id: string
  name: string
  type: string
  typecode: string
  address: string
  location: string
  pname: string
  cityname: string
  adname: string
  adcode: string
  tel: string
  rating: string
  photos: AttractionPhoto[]
}

export interface WeatherBundle {
  city: City
  weather: {
    live?: {
      province?: string
      city?: string
      stationCode?: string
      weather?: string
      temperature?: string
      feelsLike?: string
      windDirection?: string
      windPower?: string
      humidity?: string
      precipitation?: string
      reportTime?: string
    }
    forecasts?: DailyForecast[]
    cacheHit?: boolean
    ttlSeconds?: number
    source?: string
    message?: string
  }
  hourlyForecasts: HourlyForecast[]
  dailyForecasts: DailyForecast[]
  attractions: Attraction[]
  comments: Comment[]
  message?: string
}
