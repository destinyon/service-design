package com.weather.manor.repository;

import com.weather.manor.domain.City;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CityRepository extends JpaRepository<City, String> {
    List<City> findByProvinceCodeOrderByCityNameAsc(String provinceCode);

    List<City> findTop20ByCityNameContainingOrProvinceNameContainingOrderByCityNameAsc(String cityName, String provinceName);
}

