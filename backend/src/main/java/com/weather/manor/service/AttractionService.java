package com.weather.manor.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weather.manor.common.BusinessException;
import com.weather.manor.domain.Attraction;
import com.weather.manor.domain.City;
import com.weather.manor.dto.AttractionDto;
import com.weather.manor.repository.AttractionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AttractionService {
    private static final int MAX_ATTRACTIONS = 12;
    private static final String SCENIC_TYPE = "110000";
    private static final TypeReference<List<AttractionDto.Photo>> PHOTO_LIST_TYPE = new TypeReference<>() {
    };

    private final AttractionRepository attractionRepository;
    private final AmapApiClient amapApiClient;
    private final ObjectMapper objectMapper;

    public AttractionService(
            AttractionRepository attractionRepository,
            AmapApiClient amapApiClient,
            ObjectMapper objectMapper
    ) {
        this.attractionRepository = attractionRepository;
        this.amapApiClient = amapApiClient;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<AttractionDto> attractions(City city) {
        List<Attraction> cached = attractionRepository.findByCityCodeOrderByDisplayOrderAscIdAsc(city.getCode());
        if (isCompleteCache(cached)) {
            return cached.stream().map(this::toDto).toList();
        }

        List<Attraction> fetched = fetchFromAmap(city);
        attractionRepository.deleteByCityCode(city.getCode());
        return attractionRepository.saveAll(fetched).stream().map(this::toDto).toList();
    }

    private List<Attraction> fetchFromAmap(City city) {
        String adcode = requireAdcode(city);
        JsonNode root = amapApiClient.get("/place/text", Map.of(
                "types", SCENIC_TYPE,
                "city", adcode,
                "citylimit", "true",
                "offset", String.valueOf(MAX_ATTRACTIONS),
                "page", "1",
                "extensions", "all",
                "output", "JSON"
        ));

        JsonNode pois = root.path("pois");
        if (!pois.isArray()) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "高德景点接口未返回 POI 列表");
        }

        List<Attraction> result = new ArrayList<>();
        for (JsonNode poi : pois) {
            if (result.size() == MAX_ATTRACTIONS) {
                break;
            }
            result.add(toEntity(city.getCode(), poi, result.size() + 1));
        }
        return result;
    }

    private Attraction toEntity(String cityCode, JsonNode poi, int displayOrder) {
        String name = text(poi, "name");
        Attraction attraction = new Attraction();
        attraction.setCityCode(cityCode);
        attraction.setAmapId(text(poi, "id"));
        attraction.setName(name.isBlank() ? "未命名景点" : name);
        attraction.setType(text(poi, "type"));
        attraction.setTypecode(text(poi, "typecode"));
        attraction.setAddress(text(poi, "address"));
        attraction.setLocation(text(poi, "location"));
        attraction.setPname(text(poi, "pname"));
        attraction.setCityname(text(poi, "cityname"));
        attraction.setAdname(text(poi, "adname"));
        attraction.setAdcode(text(poi, "adcode"));
        attraction.setTel(text(poi, "tel"));
        attraction.setRating(text(poi.path("biz_ext"), "rating"));
        attraction.setDescription(firstNonBlank(text(poi, "address"), text(poi, "type"), attraction.getName()));
        attraction.setTags(text(poi, "type"));
        attraction.setPhotosJson(writePhotos(parsePhotos(poi.path("photos"))));
        attraction.setDisplayOrder(displayOrder);
        return attraction;
    }

    private AttractionDto toDto(Attraction attraction) {
        return new AttractionDto(
                blankToEmpty(attraction.getAmapId()),
                blankToEmpty(attraction.getName()),
                blankToEmpty(attraction.getType()),
                blankToEmpty(attraction.getTypecode()),
                blankToEmpty(attraction.getAddress()),
                blankToEmpty(attraction.getLocation()),
                blankToEmpty(attraction.getPname()),
                blankToEmpty(attraction.getCityname()),
                blankToEmpty(attraction.getAdname()),
                blankToEmpty(attraction.getAdcode()),
                blankToEmpty(attraction.getTel()),
                blankToEmpty(attraction.getRating()),
                readPhotos(attraction.getPhotosJson())
        );
    }

    private List<AttractionDto.Photo> parsePhotos(JsonNode photos) {
        List<AttractionDto.Photo> result = new ArrayList<>();
        if (!photos.isArray()) {
            return result;
        }
        for (JsonNode photo : photos) {
            String url = text(photo, "url");
            if (!url.isBlank()) {
                result.add(new AttractionDto.Photo(text(photo, "title"), url));
            }
        }
        return result;
    }

    private String writePhotos(List<AttractionDto.Photo> photos) {
        try {
            return objectMapper.writeValueAsString(photos);
        } catch (JsonProcessingException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "景点图片数据解析失败");
        }
    }

    private List<AttractionDto.Photo> readPhotos(String photosJson) {
        if (photosJson == null || photosJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(photosJson, PHOTO_LIST_TYPE);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private boolean isCompleteCache(List<Attraction> attractions) {
        return !attractions.isEmpty() && attractions.stream().allMatch(item -> !blankToEmpty(item.getAmapId()).isBlank());
    }

    private String requireAdcode(City city) {
        if (city.getAdcode() == null || city.getAdcode().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "城市缺少 adcode，无法查询景点");
        }
        return city.getAdcode();
    }

    private String text(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.isNull() || node.isArray()) {
            return "";
        }
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || value.isArray() || value.isObject()) {
            return "";
        }
        String text = value.asText();
        return "[]".equals(text) || "null".equalsIgnoreCase(text) ? "" : text.trim();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value;
    }
}
