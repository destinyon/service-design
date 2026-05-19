package com.weather.manor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weather.manor.domain.Attraction;
import com.weather.manor.domain.City;
import com.weather.manor.repository.AttractionRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttractionServiceTest {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AttractionRepository attractionRepository = mock(AttractionRepository.class);
    private final AmapApiClient amapApiClient = mock(AmapApiClient.class);
    private final AttractionService attractionService = new AttractionService(attractionRepository, amapApiClient, objectMapper);

    @Test
    void attractionsFetchesCleansAndCapsAmapPois() throws Exception {
        City city = new City("cs", "AHN", "湖南省", "长沙", "430100", "", "");
        when(attractionRepository.findByCityCodeOrderByDisplayOrderAscIdAsc("cs")).thenReturn(List.of());
        when(amapApiClient.get(eq("/place/text"), any())).thenReturn(poiPayload(13));
        when(attractionRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = attractionService.attractions(city);

        assertThat(result).hasSize(12);
        assertThat(result.get(0).id()).isEqualTo("B00000000");
        assertThat(result.get(0).name()).isEqualTo("岳麓山风景名胜区0");
        assertThat(result.get(0).type()).isEqualTo("风景名胜;风景名胜;国家级景点");
        assertThat(result.get(0).rating()).isEqualTo("4.7");
        assertThat(result.get(0).photos()).hasSize(1);
        assertThat(result.get(0).photos().get(0).title()).isEmpty();
        assertThat(result.get(0).photos().get(0).url()).isEqualTo("https://example.com/0.jpg");
        verify(attractionRepository).deleteByCityCode("cs");
    }

    @Test
    void attractionsReturnsCompleteCacheWithoutCallingAmap() throws Exception {
        City city = new City("cs", "AHN", "湖南省", "长沙", "430100", "", "");
        Attraction cached = new Attraction();
        cached.setCityCode("cs");
        cached.setAmapId("B00000001");
        cached.setName("橘子洲");
        cached.setPhotosJson(objectMapper.writeValueAsString(List.of()));
        when(attractionRepository.findByCityCodeOrderByDisplayOrderAscIdAsc("cs")).thenReturn(List.of(cached));

        var result = attractionService.attractions(city);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("橘子洲");
        verify(amapApiClient, never()).get(any(), any());
    }

    private JsonNode poiPayload(int count) throws Exception {
        List<String> pois = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            pois.add("""
                    {
                      "id": "B%08d",
                      "name": "岳麓山风景名胜区%d",
                      "type": "风景名胜;风景名胜;国家级景点",
                      "typecode": "110202",
                      "address": "湖南省长沙市岳麓区",
                      "location": "112.944,28.18",
                      "pname": "湖南省",
                      "cityname": "长沙市",
                      "adname": "岳麓区",
                      "adcode": "430104",
                      "tel": "0731-88888888",
                      "biz_ext": { "rating": "4.7" },
                      "photos": [
                        { "title": [], "url": "https://example.com/%d.jpg" },
                        { "title": "空图", "url": [] }
                      ]
                    }
                    """.formatted(index, index, index));
        }
        return objectMapper.readTree("""
                {
                  "status": "1",
                  "info": "OK",
                  "infocode": "10000",
                  "count": "%d",
                  "pois": [%s]
                }
                """.formatted(count, String.join(",", pois)));
    }
}
