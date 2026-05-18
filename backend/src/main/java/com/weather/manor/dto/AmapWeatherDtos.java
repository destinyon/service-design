package com.weather.manor.dto;

import java.util.List;

public final class AmapWeatherDtos {
    private AmapWeatherDtos() {
    }

    public record AmapWeatherBundle(
            AmapLiveWeather live,
            List<WeatherDtos.DailyForecast> forecasts,
            boolean cacheHit,
            long ttlSeconds,
            String source,
            String message
    ) {
    }

    public record AmapLiveWeather(
            String province,
            String city,
            String adcode,
            String weather,
            String temperature,
            String windDirection,
            String windPower,
            String humidity,
            String reportTime
    ) {
    }
}
