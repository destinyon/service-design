package com.weather.manor.repository;

import com.weather.manor.domain.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findByUserIdOrderByPriorityDescCreatedAtDesc(Long userId);

    Optional<Favorite> findByUserIdAndCityCode(Long userId, String cityCode);

    boolean existsByUserIdAndCityCode(Long userId, String cityCode);

    void deleteByUserIdAndCityCode(Long userId, String cityCode);

    void deleteByCityCode(String cityCode);
}
