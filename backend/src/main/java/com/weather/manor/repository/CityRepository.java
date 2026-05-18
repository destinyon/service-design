package com.weather.manor.repository;

import com.weather.manor.domain.City;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CityRepository extends JpaRepository<City, String> {
    List<City> findByProvinceCodeOrderByCityNameAsc(String provinceCode);

    List<City> findByProvinceCodeAndAdcodeIsNotNullOrderByCityNameAsc(String provinceCode);

    List<City> findByAdcodeIsNotNullOrderByProvinceNameAscCityNameAsc();

    Optional<City> findFirstByProvinceCodeAndAdcodeIsNotNullOrderByAdcodeAsc(String provinceCode);

    List<City> findTop20ByCityNameContainingOrProvinceNameContainingOrderByCityNameAsc(String cityName, String provinceName);
}
