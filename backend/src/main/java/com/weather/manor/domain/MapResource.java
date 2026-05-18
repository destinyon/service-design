package com.weather.manor.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "map_resources")
public class MapResource {
    @Id
    @Column(length = 32)
    private String scopeCode;

    @Column(nullable = false, length = 64)
    private String scopeName;

    @Column(nullable = false, length = 16)
    private String level;

    @Column(nullable = false, length = 32)
    private String sourceAdcode;

    @Column(nullable = false, length = 255)
    private String sourceUrl;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String geoJson;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public String getScopeCode() {
        return scopeCode;
    }

    public void setScopeCode(String scopeCode) {
        this.scopeCode = scopeCode;
    }

    public String getScopeName() {
        return scopeName;
    }

    public void setScopeName(String scopeName) {
        this.scopeName = scopeName;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getSourceAdcode() {
        return sourceAdcode;
    }

    public void setSourceAdcode(String sourceAdcode) {
        this.sourceAdcode = sourceAdcode;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getGeoJson() {
        return geoJson;
    }

    public void setGeoJson(String geoJson) {
        this.geoJson = geoJson;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

