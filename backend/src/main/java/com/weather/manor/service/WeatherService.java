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
        List<Province> provinces = provinceRepository.findAll().stream()
                .filter(province -> isAmapAdcode(province.getCode()))
                .sorted(Comparator.comparing(Province::getName))
                .toList();
        return provinces;
    }

    public List<City> cities(String provinceCode) {
        if (provinceCode != null && !provinceCode.isBlank()) {
            List<City> cities = cityRepository.findByProvinceCodeOrderByCityNameAsc(provinceCode).stream()
                    .filter(city -> isAmapAdcode(city.getCode()) && isAmapAdcode(city.getProvinceCode()))
                    .toList();
            return cities;
        }
        List<City> cities = cityRepository.findAll().stream()
                .filter(city -> isAmapAdcode(city.getCode()) && isAmapAdcode(city.getProvinceCode()))
                .sorted(Comparator.comparing(City::getProvinceName).thenComparing(City::getCityName))
                .toList();
        return cities;
    }

    public City city(String code) {
        return cityRepository.findById(code)
                .filter(city -> isAmapAdcode(city.getCode()) && isAmapAdcode(city.getProvinceCode()))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "城市不存在"));
    }

    public WeatherBundle weatherBundle(String cityCode) {
        City city = city(cityCode);
        var weather = amapWeatherService.weatherByAdcode(city.getCode(), city.getCityName(), city.getProvinceName());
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
        var weather = amapWeatherService.weatherByAdcode(city.getCode(), city.getCityName(), city.getProvinceName());
        return new SyncResult(cityCode, city.getCityName(), weather.cacheHit(), weather.ttlSeconds(), "已刷新天气缓存");
    }

    private boolean isAmapAdcode(String value) {
        return value != null && value.matches("\\d{6}");
    }
}
