<script setup lang="ts">
import type { HourlyForecast } from '../types/weather'

defineProps<{
  forecasts: HourlyForecast[]
}>()

function numberFromTemperature(value: string) {
  const matched = value?.match(/-?\d+(\.\d+)?/)
  return matched ? Number(matched[0]) : null
}

function temperatureClass(value: string) {
  const temperature = numberFromTemperature(value)
  if (temperature === null) return ''
  if (temperature >= 30) return 'temp-hot'
  if (temperature >= 25) return 'temp-warm'
  if (temperature >= 18) return 'temp-mild'
  return 'temp-cool'
}
</script>

<template>
  <div class="hourly-matrix" :style="{ '--forecast-count': forecasts.length }" aria-label="未来 48 小时天气矩阵">
    <div class="matrix-row time-row">
      <div class="matrix-head">时间</div>
      <div v-for="item in forecasts" :key="`time-${item.time}-${item.temperature}`" class="matrix-cell time-cell">
        {{ item.time }}
      </div>
    </div>

    <div class="matrix-row">
      <div class="matrix-head">天气</div>
      <div v-for="item in forecasts" :key="`icon-${item.time}-${item.temperature}`" class="matrix-cell weather-cell">
        <img v-if="item.iconUrl" :src="item.iconUrl" alt="" />
        <span v-else>-</span>
      </div>
    </div>

    <div class="matrix-row">
      <div class="matrix-head">降水</div>
      <div v-for="item in forecasts" :key="`rain-${item.time}-${item.precipitation}`" class="matrix-cell">
        {{ item.precipitation }}
      </div>
    </div>

    <div class="matrix-row">
      <div class="matrix-head">气温</div>
      <div
        v-for="item in forecasts"
        :key="`temp-${item.time}-${item.temperature}`"
        class="matrix-cell temp-cell"
        :class="temperatureClass(item.temperature)"
      >
        {{ item.temperature }}
      </div>
    </div>

    <div class="matrix-row">
      <div class="matrix-head">风速</div>
      <div v-for="item in forecasts" :key="`speed-${item.time}-${item.windSpeed}`" class="matrix-cell">
        {{ item.windSpeed }}
      </div>
    </div>

    <div class="matrix-row">
      <div class="matrix-head">风向</div>
      <div v-for="item in forecasts" :key="`wind-${item.time}-${item.windDirection}`" class="matrix-cell">
        {{ item.windDirection }}
      </div>
    </div>

    <div class="matrix-row">
      <div class="matrix-head">湿度</div>
      <div v-for="item in forecasts" :key="`humidity-${item.time}-${item.humidity}`" class="matrix-cell">
        {{ item.humidity }}
      </div>
    </div>
  </div>
</template>

<style scoped>
.hourly-matrix {
  overflow-x: auto;
  border: 1px solid #d8e8fb;
  border-radius: 18px;
  background: #fff;
}

.matrix-row {
  display: grid;
  grid-template-columns: 92px repeat(var(--forecast-count, 16), minmax(78px, 1fr));
  min-width: 1360px;
}

.matrix-row + .matrix-row {
  border-top: 1px solid #edf3fb;
}

.matrix-head,
.matrix-cell {
  min-height: 52px;
  display: grid;
  place-items: center;
  padding: 8px 10px;
  text-align: center;
  font-size: 13px;
  color: #1f2f46;
}

.matrix-head {
  position: sticky;
  left: 0;
  z-index: 2;
  justify-items: start;
  background: #f2f6fb;
  color: #1a4f9e;
  font-weight: 700;
  box-shadow: 1px 0 0 #d8e8fb;
}

.time-row .matrix-head,
.time-cell {
  min-height: 48px;
  font-weight: 700;
}

.time-cell {
  color: #123a73;
  background: #f8fbff;
}

.weather-cell {
  min-height: 66px;
}

.weather-cell img {
  width: 34px;
  height: 34px;
  object-fit: contain;
}

.temp-cell {
  font-weight: 800;
}

.temp-cool {
  background: #dff3c7;
}

.temp-mild {
  background: #e8f7cf;
}

.temp-warm {
  background: #f3dc66;
}

.temp-hot {
  color: #fff;
  background: #e9a845;
}

@media (max-width: 760px) {
  .matrix-row {
    grid-template-columns: 78px repeat(var(--forecast-count, 16), minmax(72px, 1fr));
    min-width: 1240px;
  }
}
</style>
