package com.weather.manor.repository;

import com.weather.manor.domain.Attraction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttractionRepository extends JpaRepository<Attraction, Long> {
    List<Attraction> findByCityCodeOrderByIdAsc(String cityCode);

    List<Attraction> findByCityCodeOrderByDisplayOrderAscIdAsc(String cityCode);

    void deleteByCityCode(String cityCode);
}
