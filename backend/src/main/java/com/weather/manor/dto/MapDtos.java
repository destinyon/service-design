package com.weather.manor.dto;

import com.weather.manor.domain.City;

import java.time.LocalDateTime;
import java.util.List;

public final class MapDtos {
    private MapDtos() {
    }

    public record MapResourceResponse(
            String scopeCode,
            String scopeName,
            String level,
            String sourceAdcode,
            String sourceUrl,
            String geoJson,
            LocalDateTime updatedAt,
            List<City> cities
    ) {
    }
}

