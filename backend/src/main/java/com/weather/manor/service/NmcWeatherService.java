package com.weather.manor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.manor.common.BusinessException;
import com.weather.manor.dto.NmcWeatherDtos.NmcLiveWeather;
import com.weather.manor.dto.NmcWeatherDtos.NmcWeatherBundle;
import com.weather.manor.dto.WeatherDtos.DailyForecast;
import com.weather.manor.dto.WeatherDtos.HourlyForecast;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class NmcWeatherService {
    private static final int DAILY_FORECAST_DAYS = 7;
    private static final int HOURS_IN_48_HOUR_WINDOW = 16;
    private static final String ICON_BASE_URL = "https://image.nmc.cn/assets/img/w/40x40/3/";

    private final NmcApiClient nmcApiClient;
    private final Clock clock;
    private final long ttlSeconds;
    private final ConcurrentMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public NmcWeatherService(
            NmcApiClient nmcApiClient,
            @Value("${weather.nmc.cache-ttl-seconds:120}") long ttlSeconds
    ) {
        this(nmcApiClient, Clock.systemDefaultZone(), ttlSeconds);
    }

    NmcWeatherService(NmcApiClient nmcApiClient, Clock clock, long ttlSeconds) {
        this.nmcApiClient = nmcApiClient;
        this.clock = clock;
        this.ttlSeconds = ttlSeconds;
    }

    public WeatherSnapshot weatherByStation(String stationCode, String cityName, String provinceName) {
        CacheEntry cached = cache.get(stationCode);
        Instant now = Instant.now(clock);
        if (cached != null && cached.expiresAt().isAfter(now)) {
            long ttl = cached.expiresAt().getEpochSecond() - now.getEpochSecond();
            return cached.snapshot().withCacheState(true, ttl, "命中天气缓存");
        }

        JsonNode weatherRoot = nmcApiClient.get("/rest/weather", Map.of("stationid", stationCode)).path("data");
        NmcLiveWeather live = parseLive(weatherRoot.path("real"), stationCode, cityName, provinceName);
        List<DailyForecast> dailyForecasts = parseDailyForecasts(weatherRoot.path("predict").path("detail"));
        List<HourlyForecast> hourlyForecasts = fetchHourlyForecasts(stationCode);

        NmcWeatherBundle weather = new NmcWeatherBundle(
                live,
                dailyForecasts,
                false,
                ttlSeconds,
                "nmc",
                "已实时调用中央气象台天气接口"
        );
        WeatherSnapshot snapshot = new WeatherSnapshot(weather, hourlyForecasts);
        cache.put(stationCode, new CacheEntry(snapshot, now.plusSeconds(ttlSeconds)));
        return snapshot;
    }

    public void evict(String stationCode) {
        cache.remove(stationCode);
    }

    private List<HourlyForecast> fetchHourlyForecasts(String stationCode) {
        JsonNode hourly = nmcApiClient.get("/rest/hourly", Map.of("stationid", stationCode))
                .path("data")
                .path("hourly");
        List<HourlyForecast> result = new ArrayList<>();
        if (hourly.isArray()) {
            for (JsonNode item : hourly) {
                if (result.size() == HOURS_IN_48_HOUR_WINDOW) {
                    break;
                }
                result.add(new HourlyForecast(
                        text(item, "time"),
                        iconUrl(text(item, "code")),
                        millimeters(text(item, "precipitation")),
                        celsius(text(item, "temperature")),
                        metersPerSecond(text(item, "windSpeed")),
                        text(item, "windDirection"),
                        percent(text(item, "humidity"))
                ));
            }
        }
        if (result.size() < HOURS_IN_48_HOUR_WINDOW) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "中央气象台未返回完整的未来48小时预报");
        }
        return result;
    }

    private NmcLiveWeather parseLive(JsonNode real, String stationCode, String cityName, String provinceName) {
        if (real == null || real.isMissingNode() || real.isNull()) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "中央气象台未返回实时天气数据");
        }
        JsonNode station = real.path("station");
        JsonNode weather = real.path("weather");
        JsonNode wind = real.path("wind");
        return new NmcLiveWeather(
                text(station, "province", provinceName),
                text(station, "city", cityName),
                text(station, "code", stationCode),
                text(weather, "info"),
                text(weather, "temperature"),
                text(weather, "feelst"),
                text(wind, "direct"),
                text(wind, "power"),
                text(weather, "humidity"),
                millimeters(text(weather, "rain")),
                text(real, "publish_time")
        );
    }

    private List<DailyForecast> parseDailyForecasts(JsonNode detail) {
        List<DailyForecast> result = new ArrayList<>();
        if (detail.isArray()) {
            for (JsonNode item : detail) {
                if (result.size() == DAILY_FORECAST_DAYS) {
                    break;
                }
                JsonNode day = item.path("day");
                JsonNode night = item.path("night");
                result.add(new DailyForecast(
                        text(item, "date"),
                        week(text(item, "date")),
                        text(day.path("weather"), "info"),
                        text(night.path("weather"), "info"),
                        text(day.path("wind"), "direct"),
                        text(night.path("wind"), "direct"),
                        text(day.path("wind"), "power"),
                        text(night.path("wind"), "power"),
                        celsius(text(day.path("weather"), "temperature")),
                        celsius(text(night.path("weather"), "temperature"))
                ));
            }
        }
        if (result.size() < DAILY_FORECAST_DAYS) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "中央气象台未返回完整的未来7天预报");
        }
        return result;
    }

    private String iconUrl(String code) {
        return "--".equals(code) ? "" : ICON_BASE_URL + code + ".png";
    }

    private String week(String date) {
        try {
            return switch (LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE).getDayOfWeek()) {
                case MONDAY -> "周一";
                case TUESDAY -> "周二";
                case WEDNESDAY -> "周三";
                case THURSDAY -> "周四";
                case FRIDAY -> "周五";
                case SATURDAY -> "周六";
                case SUNDAY -> "周日";
            };
        } catch (RuntimeException e) {
            return "--";
        }
    }

    private String celsius(String value) {
        return "--".equals(value) ? value : value + "°C";
    }

    private String percent(String value) {
        return "--".equals(value) ? value : value + "%";
    }

    private String metersPerSecond(String value) {
        return "--".equals(value) ? value : value + "m/s";
    }

    private String millimeters(String value) {
        return "--".equals(value) ? value : value + "mm";
    }

    private String text(JsonNode node, String field) {
        return text(node, field, "--");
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

    private boolean isBlank(String value) {
        return value == null || value.isBlank() || "9999".equals(value) || "9999.0".equals(value) || "--".equals(value);
    }

    public record WeatherSnapshot(NmcWeatherBundle weather, List<HourlyForecast> hourlyForecasts) {
        private WeatherSnapshot withCacheState(boolean cacheHit, long ttl, String message) {
            NmcWeatherBundle current = weather();
            return new WeatherSnapshot(
                    new NmcWeatherBundle(
                            current.live(),
                            current.forecasts(),
                            cacheHit,
                            Math.max(ttl, 0),
                            current.source(),
                            message
                    ),
                    hourlyForecasts()
            );
        }
    }

    private record CacheEntry(WeatherSnapshot snapshot, Instant expiresAt) {
    }
}
