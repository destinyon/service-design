package com.weather.manor.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cities")
public class City {
    @Id
    @Column(length = 24)
    private String code;

    @Column(nullable = false, length = 16)
    private String provinceCode;

    @Column(nullable = false, length = 64)
    private String provinceName;

    @Column(nullable = false, length = 64)
    private String cityName;

    @Column(length = 16)
    private String adcode;

    @Column(length = 255)
    private String url;

    @Column(length = 255)
    private String summary;

    public City() {
    }

    public City(String code, String provinceCode, String provinceName, String cityName, String url, String summary) {
        this(code, provinceCode, provinceName, cityName, null, url, summary);
    }

    public City(String code, String provinceCode, String provinceName, String cityName, String adcode, String url, String summary) {
        this.code = code;
        this.provinceCode = provinceCode;
        this.provinceName = provinceName;
        this.cityName = cityName;
        this.adcode = adcode;
        this.url = url;
        this.summary = summary;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getProvinceCode() {
        return provinceCode;
    }

    public void setProvinceCode(String provinceCode) {
        this.provinceCode = provinceCode;
    }

    public String getProvinceName() {
        return provinceName;
    }

    public void setProvinceName(String provinceName) {
        this.provinceName = provinceName;
    }

    public String getCityName() {
        return cityName;
    }

    public void setCityName(String cityName) {
        this.cityName = cityName;
    }

    public String getAdcode() {
        return adcode;
    }

    public void setAdcode(String adcode) {
        this.adcode = adcode;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }
}
