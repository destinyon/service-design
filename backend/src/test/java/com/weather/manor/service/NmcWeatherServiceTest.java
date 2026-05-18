package com.weather.manor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weather.manor.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NmcWeatherServiceTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-05-18T12:00:00Z"), ZoneId.of("Asia/Shanghai"));

    @Test
    void weatherByStationReturnsLiveSevenDaysAndFortyEightHourWindow() {
        FakeNmcApiClient client = new FakeNmcApiClient(weatherPayload(7), hourlyPayload(16));
        NmcWeatherService service = new NmcWeatherService(client, CLOCK, 120);

        var snapshot = service.weatherByStation("Wqsps", "北京", "北京市");

        assertThat(snapshot.weather().live().weather()).isEqualTo("晴");
        assertThat(snapshot.weather().live().temperature()).isEqualTo("22.5");
        assertThat(snapshot.weather().forecasts()).hasSize(7);
        assertThat(snapshot.hourlyForecasts()).hasSize(16);
        assertThat(snapshot.hourlyForecasts().get(0).temperature()).isEqualTo("19.4°C");
        assertThat(snapshot.hourlyForecasts().get(0).iconUrl()).endsWith("/1.png");
        assertThat(client.callCount).isEqualTo(2);

        var cached = service.weatherByStation("Wqsps", "北京", "北京市");

        assertThat(cached.weather().cacheHit()).isTrue();
        assertThat(cached.weather().ttlSeconds()).isPositive();
        assertThat(client.callCount).isEqualTo(2);
    }

    @Test
    void weatherByStationThrowsWhenSevenDayForecastIsIncomplete() {
        FakeNmcApiClient client = new FakeNmcApiClient(weatherPayload(4), hourlyPayload(16));
        NmcWeatherService service = new NmcWeatherService(client, CLOCK, 120);

        assertThatThrownBy(() -> service.weatherByStation("Wqsps", "北京", "北京市"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("7");
    }

    @Test
    void weatherByStationThrowsWhenHourlyForecastIsIncomplete() {
        FakeNmcApiClient client = new FakeNmcApiClient(weatherPayload(7), hourlyPayload(8));
        NmcWeatherService service = new NmcWeatherService(client, CLOCK, 120);

        assertThatThrownBy(() -> service.weatherByStation("Wqsps", "北京", "北京市"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("48");
    }

    private static JsonNode weatherPayload(int forecastDays) {
        StringBuilder detail = new StringBuilder();
        for (int index = 0; index < forecastDays; index++) {
            if (index > 0) {
                detail.append(",");
            }
            detail.append("""
                    {
                      "date": "2026-05-%02d",
                      "day": {
                        "weather": { "info": "多云", "temperature": "25" },
                        "wind": { "direct": "东南风", "power": "微风" }
                      },
                      "night": {
                        "weather": { "info": "阴", "temperature": "18" },
                        "wind": { "direct": "东风", "power": "微风" }
                      }
                    }
                    """.formatted(18 + index));
        }
        return readJson("""
                {
                  "code": 0,
                  "msg": "success",
                  "data": {
                    "real": {
                      "station": { "code": "Wqsps", "province": "北京市", "city": "北京" },
                      "publish_time": "2026-05-18 20:45",
                      "weather": {
                        "temperature": 22.5,
                        "humidity": 68.0,
                        "rain": 0.0,
                        "info": "晴",
                        "feelst": 24.0
                      },
                      "wind": { "direct": "东南风", "power": "微风", "speed": 1.7 }
                    },
                    "predict": { "detail": [%s] }
                  }
                }
                """.formatted(detail));
    }

    private static JsonNode hourlyPayload(int hours) {
        StringBuilder hourly = new StringBuilder();
        for (int index = 0; index < hours; index++) {
            if (index > 0) {
                hourly.append(",");
            }
            hourly.append("""
                    {
                      "time": "2026/05/19 %02d:00",
                      "text": "多云",
                      "code": "1",
                      "temperature": 19.4,
                      "precipitation": 0.0,
                      "humidity": 84.4,
                      "windSpeed": 3.0,
                      "windDirection": "东南风"
                    }
                    """.formatted(index));
        }
        return readJson("""
                {
                  "code": 0,
                  "msg": "success",
                  "data": { "hourly": [%s] }
                }
                """.formatted(hourly));
    }

    private static JsonNode readJson(String value) {
        try {
            return OBJECT_MAPPER.readTree(value);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static class FakeNmcApiClient extends NmcApiClient {
        private final JsonNode weather;
        private final JsonNode hourly;
        private int callCount;

        private FakeNmcApiClient(JsonNode weather, JsonNode hourly) {
            super(new RestTemplateBuilder(), "http://example.test");
            this.weather = weather;
            this.hourly = hourly;
        }

        @Override
        public JsonNode get(String path, Map<String, String> params) {
            callCount++;
            return switch (path) {
                case "/rest/weather" -> weather;
                case "/rest/hourly" -> hourly;
                default -> throw new IllegalArgumentException(path);
            };
        }
    }
}
