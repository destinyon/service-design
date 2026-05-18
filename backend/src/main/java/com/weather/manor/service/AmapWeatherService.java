package com.weather.manor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.manor.dto.AmapWeatherDtos.AmapLiveWeather;
import com.weather.manor.dto.AmapWeatherDtos.AmapWeatherBundle;
import com.weather.manor.dto.WeatherDtos.DailyForecast;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class AmapWeatherService {
    private final AmapApiClient amapApiClient;
    private final Clock clock;
    private final long ttlSeconds;
    private final ConcurrentMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public AmapWeatherService(
            AmapApiClient amapApiClient,
            @Value("${weather.amap.cache-ttl-seconds:120}") long ttlSeconds
    ) {
        this(amapApiClient, Clock.systemDefaultZone(), ttlSeconds);
    }

    AmapWeatherService(AmapApiClient amapApiClient, Clock clock, long ttlSeconds) {
        this.amapApiClient = amapApiClient;
        this.clock = clock;
        this.ttlSeconds = ttlSeconds;
    }

    public AmapWeatherBundle weatherByAdcode(String adcode, String cityName, String provinceName) {
        CacheEntry cached = cache.get(adcode);
        if (cached != null && cached.expiresAt().isAfter(Instant.now(clock))) {
            return withCacheState(
                    cached.bundle(),
                    true,
                    cached.expiresAt().getEpochSecond() - Instant.now(clock).getEpochSecond(),
                    "命中天气缓存"
            );
        }
        AmapLiveWeather live = fetchLive(adcode, cityName, provinceName);
        List<DailyForecast> forecasts = fetchForecasts(adcode);
        String message = isBlank(live.weather()) ? "高德暂未返回该城市实时天气数据" : "已实时调用高德天气接口";
        AmapWeatherBundle bundle = new AmapWeatherBundle(live, forecasts, false, ttlSeconds, "amap", message);
        cache.put(adcode, new CacheEntry(bundle, Instant.now(clock).plusSeconds(ttlSeconds)));
        return bundle;
    }

    private AmapLiveWeather fetchLive(String adcode, String cityName, String provinceName) {
        JsonNode root = amapApiClient.get("/weather/weatherInfo", Map.of(
                "city", adcode,
                "extensions", "base"
        ));
        JsonNode live = first(root.path("lives"));
        return new AmapLiveWeather(
                text(live, "province", provinceName),
                text(live, "city", cityName),
                text(live, "adcode", adcode),
                text(live, "weather", "--"),
                text(live, "temperature", "--"),
                text(live, "winddirection", "--"),
                text(live, "windpower", "--"),
                text(live, "humidity", "--"),
                text(live, "reporttime", "--")
        );
    }

    private List<DailyForecast> fetchForecasts(String adcode) {
        JsonNode root = amapApiClient.get("/weather/weatherInfo", Map.of(
                "city", adcode,
                "extensions", "all"
        ));
        JsonNode forecast = first(root.path("forecasts"));
        JsonNode casts = forecast.path("casts");
        List<DailyForecast> result = new ArrayList<>();
        if (casts.isArray()) {
            for (JsonNode cast : casts) {
                result.add(new DailyForecast(
                        text(cast, "date", "--"),
                        text(cast, "week", "--"),
                        text(cast, "dayweather", "--"),
                        text(cast, "nightweather", "--"),
                        text(cast, "daywind", "--"),
                        text(cast, "nightwind", "--"),
                        text(cast, "daypower", "--"),
                        text(cast, "nightpower", "--"),
                        temperature(text(cast, "daytemp", "--")),
                        temperature(text(cast, "nighttemp", "--"))
                ));
            }
        }
        return result;
    }

    private AmapWeatherBundle withCacheState(AmapWeatherBundle bundle, boolean cacheHit, long ttl, String message) {
        return new AmapWeatherBundle(bundle.live(), bundle.forecasts(), cacheHit, Math.max(ttl, 0), bundle.source(), message);
    }

    private JsonNode first(JsonNode array) {
        return array != null && array.isArray() && !array.isEmpty() ? array.get(0) : null;
    }

    private String text(JsonNode node, String field, String fallback) {
        if (node == null || node.isMissingNode() || node.isNull() || node.isArray()) {
            return fallback;
        }
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || value.isArray() || value.isObject()) {
            return fallback;
        }
        String text = value.asText();
        return isBlank(text) ? fallback : text;
    }

    private String temperature(String value) {
        return "--".equals(value) ? value : value + "°C";
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank() || "--".equals(value);
    }

    private record CacheEntry(AmapWeatherBundle bundle, Instant expiresAt) {
    }
}
