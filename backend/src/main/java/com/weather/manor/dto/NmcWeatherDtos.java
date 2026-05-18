package com.weather.manor.dto;

import java.util.List;

public final class NmcWeatherDtos {
    private NmcWeatherDtos() {
    }

    public record NmcWeatherBundle(
            NmcLiveWeather live,
            List<WeatherDtos.DailyForecast> forecasts,
            boolean cacheHit,
            long ttlSeconds,
            String source,
            String message
    ) {
    }

    public record NmcLiveWeather(
            String province,
            String city,
            String stationCode,
            String weather,
            String temperature,
            String feelsLike,
            String windDirection,
            String windPower,
            String humidity,
            String precipitation,
            String reportTime
    ) {
    }
}
