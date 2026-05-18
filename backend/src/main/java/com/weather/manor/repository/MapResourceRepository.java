package com.weather.manor.repository;

import com.weather.manor.domain.MapResource;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MapResourceRepository extends JpaRepository<MapResource, String> {
}

