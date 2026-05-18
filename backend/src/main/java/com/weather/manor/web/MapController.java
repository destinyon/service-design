package com.weather.manor.web;

import com.weather.manor.common.ApiResponse;
import com.weather.manor.domain.MapResource;
import com.weather.manor.dto.MapDtos.MapResourceResponse;
import com.weather.manor.service.MapResourceService;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/maps")
public class MapController {
    private final MapResourceService mapResourceService;

    public MapController(MapResourceService mapResourceService) {
        this.mapResourceService = mapResourceService;
    }

    @GetMapping("/china")
    public ApiResponse<MapResourceResponse> china() {
        return ApiResponse.success(mapResourceService.chinaMap());
    }

    @GetMapping("/provinces/{provinceCode}")
    public ApiResponse<MapResourceResponse> province(@PathVariable String provinceCode) {
        return ApiResponse.success(mapResourceService.provinceMap(provinceCode));
    }
}

