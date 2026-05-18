package com.weather.manor.dto;

import java.util.List;

public final class AmapMapDtos {
    private AmapMapDtos() {
    }

    public record MapBoundaryResponse(
            String scopeCode,
            String scopeName,
            String scopeLevel,
            List<MapRegion> regions
    ) {
    }

    public record MapRegion(
            String code,
            String name,
            String level,
            String parentCode,
            List<List<List<Double>>> polygons
    ) {
    }
}
