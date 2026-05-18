package com.weather.manor.dto;

import com.weather.manor.domain.Attraction;
import com.weather.manor.domain.City;
import com.weather.manor.dto.AmapWeatherDtos.AmapWeatherBundle;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class WeatherDtos {
    private WeatherDtos() {
    }

    public record WeatherBundle(
            City city,
            AmapWeatherBundle weather,
            List<HourlyForecast> hourlyForecasts,
            List<DailyForecast> dailyForecasts,
            List<Attraction> attractions,
            List<CommentDto> comments,
            boolean stale,
            String message
    ) {
    }

    public record FavoriteRequest(@NotBlank String cityCode, Integer priority) {
    }

    public record FavoritePriorityRequest(Integer priority) {
    }

    public record CommentRequest(@NotBlank @Size(max = 500) String content, Long parentId) {
    }

    public record SyncResult(String cityCode, String cityName, boolean cacheHit, long ttlSeconds, String message) {
    }

    public record HourlyForecast(
            String time,
            String iconUrl,
            String precipitation,
            String temperature,
            String windSpeed,
            String windDirection,
            String humidity
    ) {
    }

    public record DailyForecast(
            String date,
            String week,
            String dayWeather,
            String nightWeather,
            String dayWindDirection,
            String nightWindDirection,
            String dayWindPower,
            String nightWindPower,
            String highTemperature,
            String lowTemperature
    ) {
    }
}
