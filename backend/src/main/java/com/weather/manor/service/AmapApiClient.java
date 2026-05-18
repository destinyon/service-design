package com.weather.manor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.manor.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.Map;

@Service
public class AmapApiClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String key;

    public AmapApiClient(
            RestTemplateBuilder restTemplateBuilder,
            @Value("${weather.amap.base-url:https://restapi.amap.com/v3}") String baseUrl,
            @Value("${weather.amap.key:}") String key
    ) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(8))
                .build();
        this.baseUrl = baseUrl;
        this.key = key == null ? "" : key.trim();
    }

    public boolean hasUsableKey() {
        return !key.isBlank() && !key.startsWith("test-");
    }

    public JsonNode get(String path, Map<String, String> params) {
        if (!hasUsableKey()) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "高德 Key 未配置");
        }
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl + path)
                .queryParam("key", key);
        params.forEach(builder::queryParam);
        try {
            JsonNode root = restTemplate.getForObject(builder.toUriString(), JsonNode.class);
            if (root == null) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "高德接口返回为空");
            }
            if (!"1".equals(root.path("status").asText())) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, root.path("info").asText("高德接口异常"));
            }
            return root;
        } catch (BusinessException e) {
            throw e;
        } catch (RestClientException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "高德接口暂不可用");
        }
    }
}
