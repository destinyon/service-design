package com.weather.manor.service;

import com.weather.manor.domain.City;
import com.weather.manor.domain.MapResource;
import com.weather.manor.domain.Province;
import com.weather.manor.repository.CityRepository;
import com.weather.manor.repository.MapResourceRepository;
import com.weather.manor.repository.ProvinceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MapResourceServiceTest {
    private final MapResourceRepository mapResourceRepository = mock(MapResourceRepository.class);
    private final ProvinceRepository provinceRepository = mock(ProvinceRepository.class);
    private final CityRepository cityRepository = mock(CityRepository.class);
    private final RestTemplate restTemplate = mock(RestTemplate.class);
    private final MapResourceService service = new MapResourceService(
            mapResourceRepository,
            provinceRepository,
            cityRepository,
            new RestTemplateBuilder()
    );

    @Test
    void provinceMapUsesSimpleDatavGeoJsonForTaiwan() {
        ReflectionTestUtils.setField(service, "restTemplate", restTemplate);
        Province province = new Province("ATW", "Taiwan", "/publish/forecast/ATW.html");
        City taipei = new City("VrMVF", "ATW", "Taiwan", "Taipei", "710100", "", "");
        String fullUrl = "https://geo.datav.aliyun.com/areas_v3/bound/710000_full.json";
        String simpleUrl = "https://geo.datav.aliyun.com/areas_v3/bound/710000.json";
        byte[] geoJson = """
                {"type":"FeatureCollection","features":[{"type":"Feature","properties":{"adcode":710000,"name":"Taiwan"},"geometry":{"type":"MultiPolygon","coordinates":[]}}]}
                """.getBytes(StandardCharsets.UTF_8);

        when(provinceRepository.findById("ATW")).thenReturn(Optional.of(province));
        when(cityRepository.findFirstByProvinceCodeAndAdcodeIsNotNullOrderByAdcodeAsc("ATW")).thenReturn(Optional.of(taipei));
        when(cityRepository.findByProvinceCodeAndAdcodeIsNotNullOrderByCityNameAsc("ATW")).thenReturn(List.of(taipei));
        when(mapResourceRepository.findById("ATW")).thenReturn(Optional.empty());
        when(restTemplate.getForObject(simpleUrl, byte[].class)).thenReturn(geoJson);
        when(mapResourceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.provinceMap("ATW");

        assertThat(response.sourceAdcode()).isEqualTo("710000");
        assertThat(response.sourceUrl()).isEqualTo(simpleUrl);
        assertThat(response.geoJson()).contains("FeatureCollection");
        assertThat(response.cities()).hasSize(1);
        verify(restTemplate, never()).getForObject(fullUrl, byte[].class);
    }

    @Test
    void simpleDatavGeoJsonCacheIsAcceptedForTaiwanProvinceMap() {
        MapResource cached = new MapResource();
        cached.setScopeCode("ATW");
        cached.setScopeName("Taiwan");
        cached.setLevel("province");
        cached.setSourceAdcode("710000");
        cached.setSourceUrl("https://geo.datav.aliyun.com/areas_v3/bound/710000.json");
        cached.setGeoJson("{\"type\":\"FeatureCollection\",\"features\":[]}");
        Province province = new Province("ATW", "Taiwan", "/publish/forecast/ATW.html");
        City taipei = new City("VrMVF", "ATW", "Taiwan", "Taipei", "710100", "", "");

        when(provinceRepository.findById("ATW")).thenReturn(Optional.of(province));
        when(cityRepository.findFirstByProvinceCodeAndAdcodeIsNotNullOrderByAdcodeAsc("ATW")).thenReturn(Optional.of(taipei));
        when(cityRepository.findByProvinceCodeAndAdcodeIsNotNullOrderByCityNameAsc("ATW")).thenReturn(List.of(taipei));
        when(mapResourceRepository.findById("ATW")).thenReturn(Optional.of(cached));

        var response = service.provinceMap("ATW");

        assertThat(response.sourceUrl()).endsWith("710000.json");
    }
}
