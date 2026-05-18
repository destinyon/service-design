package com.weather.manor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.manor.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.Map;

@Service
public class NmcApiClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;

    public NmcApiClient(
            RestTemplateBuilder restTemplateBuilder,
            @Value("${weather.nmc.base-url:http://www.nmc.cn}") String baseUrl
    ) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(8))
                .build();
        this.baseUrl = baseUrl;
    }

    public JsonNode get(String path, Map<String, String> params) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl + path);
        params.forEach(builder::queryParam);

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT, "application/json,text/plain,*/*");
        headers.set(HttpHeaders.USER_AGENT, "Mozilla/5.0 WeatherManor/1.0");

        try {
            JsonNode root = restTemplate.exchange(
                    builder.toUriString(),
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    JsonNode.class
            ).getBody();
            if (root == null || root.isNull()) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "中央气象台接口返回为空");
            }
            if (root.has("code") && root.path("code").asInt(-1) != 0) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, root.path("msg").asText("中央气象台接口异常"));
            }
            return root;
        } catch (BusinessException e) {
            throw e;
        } catch (RestClientException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "中央气象台接口暂不可用");
        }
    }
}
