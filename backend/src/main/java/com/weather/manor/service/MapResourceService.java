package com.weather.manor.service;

import com.weather.manor.common.BusinessException;
import com.weather.manor.domain.City;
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
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MapResourceService {
    private static final Logger log = LoggerFactory.getLogger(MapResourceService.class);
    private static final String DATAV_BASE = "https://geo.datav.aliyun.com/areas_v3/bound/";
    private static final String TAIWAN_ADCODE = "710000";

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
        MapResource resource = loadOrFetch("100000", "中国", "country", "100000");
        return toResponse(resource, null);
    }

    public MapResourceResponse provinceMap(String provinceCode) {
        Province province = provinceRepository.findById(provinceCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "省份不存在"));
        String provinceAdcode = provinceAdcode(provinceCode);
        MapResource resource = loadOrFetch(province.getCode(), province.getName(), "province", provinceAdcode);
        return toResponse(resource, province.getCode());
    }

    private MapResource loadOrFetch(String scopeCode, String scopeName, String level, String adcode) {
        return mapResourceRepository.findById(scopeCode)
                .filter(resource -> !looksMojibake(resource.getGeoJson()))
                .filter(resource -> isExpectedMapResource(resource, adcode))
                .orElseGet(() -> fetchAndSave(scopeCode, scopeName, level, adcode));
    }

    private MapResource fetchAndSave(String scopeCode, String scopeName, String level, String adcode) {
        String sourceUrl = datavSourceUrl(adcode);
        try {
            byte[] body = restTemplate.getForObject(sourceUrl, byte[].class);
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
        } catch (RestClientException e) {
            log.error("Failed to fetch map resource from {}", sourceUrl, e);
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "地图服务暂不可用");
        }
    }

    private String provinceAdcode(String provinceCode) {
        City city = cityRepository.findFirstByProvinceCodeAndAdcodeIsNotNullOrderByAdcodeAsc(provinceCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "省份缺少城市 adcode"));
        return city.getAdcode().substring(0, 2) + "0000";
    }

    private boolean looksMojibake(String value) {
        return value != null && (value.contains("锟") || value.contains("閸") || value.contains("閻") || value.contains("鐢"));
    }

    private boolean isExpectedMapResource(MapResource resource, String adcode) {
        return resource.getSourceUrl() != null && resource.getSourceUrl().equals(datavSourceUrl(adcode));
    }

    private String datavSourceUrl(String adcode) {
        String suffix = TAIWAN_ADCODE.equals(adcode) ? ".json" : "_full.json";
        return DATAV_BASE + adcode + suffix;
    }

    private MapResourceResponse toResponse(MapResource resource, String provinceCode) {
        List<City> cities = provinceCode == null
                ? List.of()
                : cityRepository.findByProvinceCodeAndAdcodeIsNotNullOrderByCityNameAsc(provinceCode);
        return new MapResourceResponse(
                resource.getScopeCode(),
                resource.getScopeName(),
                resource.getLevel(),
                resource.getSourceAdcode(),
                resource.getSourceUrl(),
                resource.getGeoJson(),
                resource.getUpdatedAt(),
                cities
        );
    }
}
