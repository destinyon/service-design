package com.weather.manor.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "attractions")
public class Attraction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 24)
    private String cityCode;

    @Column(nullable = false, length = 96)
    private String name;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(length = 128)
    private String address;

    @Column(length = 128)
    private String tags;

    public Attraction() {
    }

    public Attraction(String cityCode, String name, String description, String address, String tags) {
        this.cityCode = cityCode;
        this.name = name;
        this.description = description;
        this.address = address;
        this.tags = tags;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCityCode() {
        return cityCode;
    }

    public void setCityCode(String cityCode) {
        this.cityCode = cityCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }
}

