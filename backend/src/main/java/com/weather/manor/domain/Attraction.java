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

    @Column(name = "amap_id", length = 64)
    private String amapId;

    @Column(name = "poi_type", length = 128)
    private String type;

    @Column(length = 24)
    private String typecode;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(length = 255)
    private String address;

    @Column(length = 128)
    private String tags;

    @Column(length = 64)
    private String location;

    @Column(length = 64)
    private String pname;

    @Column(length = 64)
    private String cityname;

    @Column(length = 64)
    private String adname;

    @Column(length = 24)
    private String adcode;

    @Column(length = 64)
    private String tel;

    @Column(length = 16)
    private String rating;

    @Lob
    @Column(name = "photos_json", columnDefinition = "LONGTEXT")
    private String photosJson;

    @Column(name = "display_order")
    private Integer displayOrder;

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

    public String getAmapId() {
        return amapId;
    }

    public void setAmapId(String amapId) {
        this.amapId = amapId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTypecode() {
        return typecode;
    }

    public void setTypecode(String typecode) {
        this.typecode = typecode;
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

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getPname() {
        return pname;
    }

    public void setPname(String pname) {
        this.pname = pname;
    }

    public String getCityname() {
        return cityname;
    }

    public void setCityname(String cityname) {
        this.cityname = cityname;
    }

    public String getAdname() {
        return adname;
    }

    public void setAdname(String adname) {
        this.adname = adname;
    }

    public String getAdcode() {
        return adcode;
    }

    public void setAdcode(String adcode) {
        this.adcode = adcode;
    }

    public String getTel() {
        return tel;
    }

    public void setTel(String tel) {
        this.tel = tel;
    }

    public String getRating() {
        return rating;
    }

    public void setRating(String rating) {
        this.rating = rating;
    }

    public String getPhotosJson() {
        return photosJson;
    }

    public void setPhotosJson(String photosJson) {
        this.photosJson = photosJson;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}
