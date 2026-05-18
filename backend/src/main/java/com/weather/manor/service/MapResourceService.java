package com.weather.manor.service;

import com.weather.manor.common.BusinessException;
import com.weather.manor.domain.MapResource;
import com.weather.manor.domain.Province;
import com.weather.manor.dto.MapDtos.MapResourceResponse;
import com.weather.manor.repository.CityRepository;
import com.weather.manor.repository.MapResourceRepository;
import com.weather.manor.repository.ProvinceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class MapResourceService {
    private static final Logger log = LoggerFactory.getLogger(MapResourceService.class);
    private static final String DATAV_BASE = "https://geo.datav.aliyun.com/areas_v3/bound/";
    private static final String TAIWAN_LOCAL_SOURCE = "local:taiwan-city-partitions";

    private final RestTemplate restTemplate;
    private final MapResourceRepository mapResourceRepository;
    private final ProvinceRepository provinceRepository;
    private final CityRepository cityRepository;

    public MapResourceService(
            MapResourceRepository mapResourceRepository,
            ProvinceRepository provinceRepository,
            CityRepository cityRepository,
            RestTemplateBuilder restTemplateBuilder
    ) {
        this.mapResourceRepository = mapResourceRepository;
        this.provinceRepository = provinceRepository;
        this.cityRepository = cityRepository;
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(8))
                .build();
    }

    public MapResourceResponse chinaMap() {
        MapResource resource = loadOrFetch("100000", "中国", "country", "100000", true);
        return toResponse(resource, null);
    }

    public MapResourceResponse provinceMap(String provinceCode) {
        Province province = provinceRepository.findById(provinceCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "省份不存在"));
        if ("710000".equals(province.getCode())) {
            return toResponse(loadOrCreateTaiwanMap(province), province.getCode());
        }
        MapResource resource = loadOrFetch(province.getCode(), province.getName(), "province", province.getCode(), true);
        return toResponse(resource, province.getCode());
    }

    private MapResource loadOrFetch(String scopeCode, String scopeName, String level, String adcode, boolean full) {
        return mapResourceRepository.findById(scopeCode)
                .filter(resource -> !looksMojibake(resource.getGeoJson()))
                .filter(resource -> isExpectedMapResource(resource, adcode, full))
                .orElseGet(() -> fetchAndSave(scopeCode, scopeName, level, adcode, full));
    }

    private MapResource loadOrCreateTaiwanMap(Province province) {
        return mapResourceRepository.findById(province.getCode())
                .filter(resource -> TAIWAN_LOCAL_SOURCE.equals(resource.getSourceUrl()))
                .filter(resource -> !looksMojibake(resource.getGeoJson()))
                .filter(resource -> resource.getGeoJson().contains("高雄市"))
                .orElseGet(() -> {
                    MapResource resource = new MapResource();
                    resource.setScopeCode(province.getCode());
                    resource.setScopeName(province.getName());
                    resource.setLevel("province");
                    resource.setSourceAdcode(province.getCode());
                    resource.setSourceUrl(TAIWAN_LOCAL_SOURCE);
                    resource.setGeoJson(taiwanCityGeoJson());
                    resource.setUpdatedAt(LocalDateTime.now());
                    return mapResourceRepository.save(resource);
                });
    }

    private MapResource fetchAndSave(String scopeCode, String scopeName, String level, String adcode, boolean full) {
        String sourceUrl = DATAV_BASE + adcode + (full ? "_full" : "") + ".json";
        try {
            byte[] body = fetchBytes(sourceUrl);
            String geoJson = body == null ? null : new String(body, StandardCharsets.UTF_8);
            if (geoJson == null || !geoJson.contains("FeatureCollection")) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "地图服务返回数据无效");
            }
            MapResource resource = new MapResource();
            resource.setScopeCode(scopeCode);
            resource.setScopeName(scopeName);
            resource.setLevel(level);
            resource.setSourceAdcode(adcode);
            resource.setSourceUrl(sourceUrl);
            resource.setGeoJson(geoJson);
            resource.setUpdatedAt(LocalDateTime.now());
            return mapResourceRepository.save(resource);
        } catch (BusinessException e) {
            throw e;
        } catch (HttpClientErrorException.NotFound e) {
            if (full) {
                log.info("Full map resource not found from {}, using plain boundary", sourceUrl);
                return fetchAndSave(scopeCode, scopeName, level, adcode, false);
            }
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "地图服务暂不可用");
        } catch (RestClientException e) {
            log.error("Failed to fetch map resource from {}", sourceUrl, e);
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "地图服务暂不可用");
        }
    }

    private byte[] fetchBytes(String sourceUrl) {
        RestClientException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                return restTemplate.getForObject(sourceUrl, byte[].class);
            } catch (HttpClientErrorException.NotFound e) {
                throw e;
            } catch (RestClientException e) {
                last = e;
                log.warn("Map resource fetch attempt {} failed from {}", attempt, sourceUrl);
            }
        }
        throw last == null ? new BusinessException(HttpStatus.BAD_GATEWAY, "地图服务暂不可用") : last;
    }

    private boolean looksMojibake(String value) {
        return value != null && (value.contains("�") || value.contains("鍙") || value.contains("鐪") || value.contains("甯"));
    }

    private boolean isExpectedMapResource(MapResource resource, String adcode, boolean full) {
        String expectedSuffix = adcode + (full ? "_full" : "") + ".json";
        return resource.getSourceUrl() != null && resource.getSourceUrl().endsWith(expectedSuffix);
    }

    private MapResourceResponse toResponse(MapResource resource, String provinceCode) {
        return new MapResourceResponse(
                resource.getScopeCode(),
                resource.getScopeName(),
                resource.getLevel(),
                resource.getSourceAdcode(),
                resource.getSourceUrl(),
                resource.getGeoJson(),
                resource.getUpdatedAt(),
                provinceCode == null ? java.util.List.of() : cityRepository.findByProvinceCodeOrderByCityNameAsc(provinceCode)
        );
    }

    private String taiwanCityGeoJson() {
        return """
                {"type":"FeatureCollection","features":[
                %s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s
                ]}
                """.formatted(
                feature("台北市", 121.45, 24.98, 121.62, 25.14),
                feature("新北市", 121.24, 24.78, 122.02, 25.32),
                feature("基隆市", 121.62, 25.05, 121.82, 25.18),
                feature("桃园市", 120.95, 24.82, 121.36, 25.16),
                feature("新竹市", 120.90, 24.72, 121.02, 24.86),
                feature("新竹县", 120.95, 24.48, 121.35, 24.90),
                feature("苗栗县", 120.62, 24.18, 121.03, 24.70),
                feature("台中市", 120.45, 23.98, 121.10, 24.46),
                feature("彰化县", 120.20, 23.78, 120.62, 24.18),
                feature("南投县", 120.62, 23.45, 121.38, 24.18),
                feature("云林县", 120.08, 23.45, 120.52, 23.88),
                feature("嘉义市", 120.38, 23.42, 120.50, 23.55),
                feature("嘉义县", 120.10, 23.18, 120.88, 23.58),
                feature("台南市", 120.00, 22.85, 120.55, 23.35),
                feature("高雄市", 120.08, 22.45, 120.92, 23.25),
                feature("屏东县", 120.36, 21.88, 120.96, 22.72),
                feature("宜兰县", 121.45, 24.30, 122.05, 24.98),
                feature("花莲县", 121.05, 23.35, 121.78, 24.42),
                feature("台东县", 120.82, 22.05, 121.55, 23.45),
                feature("澎湖县", 119.38, 23.18, 119.78, 23.82),
                feature("金门县", 118.20, 24.30, 118.55, 24.58),
                feature("连江县", 119.88, 25.90, 120.32, 26.38)
        );
    }

    private String feature(String name, double west, double south, double east, double north) {
        return """
                {"type":"Feature","properties":{"name":"%s"},"geometry":{"type":"Polygon","coordinates":[[[%f,%f],[%f,%f],[%f,%f],[%f,%f],[%f,%f]]]}}
                """.formatted(name, west, south, east, south, east, north, west, north, west, south);
    }
}
