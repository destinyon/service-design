package com.weather.manor.dto;

import java.util.List;

public record AttractionDto(
        String id,
        String name,
        String type,
        String typecode,
        String address,
        String location,
        String pname,
        String cityname,
        String adname,
        String adcode,
        String tel,
        String rating,
        List<Photo> photos
) {
    public record Photo(String title, String url) {
    }
}
