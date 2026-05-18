package com.weather.manor.service;

import com.weather.manor.common.BusinessException;
import com.weather.manor.domain.City;
import com.weather.manor.domain.Province;
import com.weather.manor.dto.WeatherDtos.SyncResult;
import com.weather.manor.dto.WeatherDtos.WeatherBundle;
import com.weather.manor.repository.AttractionRepository;
import com.weather.manor.repository.CityRepository;
import com.weather.manor.repository.CommentRepository;
import com.weather.manor.repository.ProvinceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class WeatherService {
    private final AmapWeatherService amapWeatherService;
    private final ProvinceRepository provinceRepository;
    private final CityRepository cityRepository;
    private final AttractionRepository attractionRepository;
    private final CommentRepository commentRepository;
    private final CommentDtoMapper commentDtoMapper;

    public WeatherService(
            AmapWeatherService amapWeatherService,
            ProvinceRepository provinceRepository,
            CityRepository cityRepository,
            AttractionRepository attractionRepository,
            CommentRepository commentRepository,
            CommentDtoMapper commentDtoMapper
    ) {
        this.amapWeatherService = amapWeatherService;
        this.provinceRepository = provinceRepository;
        this.cityRepository = cityRepository;
        this.attractionRepository = attractionRepository;
        this.commentRepository = commentRepository;
        this.commentDtoMapper = commentDtoMapper;
    }

    public List<Province> provinces() {
        return provinceRepository.findAll().stream()
                .sorted(Comparator.comparing(Province::getName))
                .toList();
    }

    public List<City> cities(String provinceCode) {
        if (provinceCode != null && !provinceCode.isBlank()) {
            return cityRepository.findByProvinceCodeAndAdcodeIsNotNullOrderByCityNameAsc(provinceCode);
        }
        return cityRepository.findByAdcodeIsNotNullOrderByProvinceNameAscCityNameAsc();
    }

    public City city(String code) {
        return cityRepository.findById(code)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "城市不存在"));
    }

    public WeatherBundle weatherBundle(String cityCode) {
        City city = city(cityCode);
        var weather = amapWeatherService.weatherByAdcode(requireAdcode(city), city.getCityName(), city.getProvinceName());
        return new WeatherBundle(
                city,
                weather,
                List.of(),
                weather.forecasts(),
                attractionRepository.findByCityCodeOrderByIdAsc(cityCode),
                commentDtoMapper.toDtos(commentRepository.findByCityCodeOrderByCreatedAtAsc(cityCode)),
                false,
                weather.message()
        );
    }

    public SyncResult syncCity(String cityCode) {
        City city = city(cityCode);
        var weather = amapWeatherService.weatherByAdcode(requireAdcode(city), city.getCityName(), city.getProvinceName());
        return new SyncResult(cityCode, city.getCityName(), weather.cacheHit(), weather.ttlSeconds(), "已刷新天气缓存");
    }

    private String requireAdcode(City city) {
        if (city.getAdcode() == null || city.getAdcode().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "城市缺少 adcode");
        }
        return city.getAdcode();
    }
}
