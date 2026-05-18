package com.weather.manor.web;

import com.weather.manor.common.ApiResponse;
import com.weather.manor.domain.City;
import com.weather.manor.domain.Province;
import com.weather.manor.dto.CommentDto;
import com.weather.manor.dto.WeatherDtos.CommentRequest;
import com.weather.manor.dto.WeatherDtos.SyncResult;
import com.weather.manor.dto.WeatherDtos.WeatherBundle;
import com.weather.manor.service.UserService;
import com.weather.manor.service.WeatherService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class WeatherController {
    private final WeatherService weatherService;
    private final UserService userService;

    public WeatherController(WeatherService weatherService, UserService userService) {
        this.weatherService = weatherService;
        this.userService = userService;
    }

    @GetMapping("/provinces")
    public ApiResponse<List<Province>> provinces() {
        return ApiResponse.success(weatherService.provinces());
    }

    @GetMapping("/cities")
    public ApiResponse<List<City>> cities(
            @RequestParam(required = false) String provinceCode
    ) {
        return ApiResponse.success(weatherService.cities(provinceCode));
    }

    @GetMapping("/cities/{code}")
    public ApiResponse<City> city(@PathVariable String code) {
        return ApiResponse.success(weatherService.city(code));
    }

    @GetMapping("/weather/cities/{code}")
    public ApiResponse<WeatherBundle> weather(@PathVariable String code) {
        return ApiResponse.success(weatherService.weatherBundle(code));
    }

    @GetMapping("/weather/cities/{code}/comments")
    public ApiResponse<List<CommentDto>> comments(@PathVariable String code) {
        return ApiResponse.success(weatherService.weatherBundle(code).comments());
    }

    @PostMapping("/weather/cities/{code}/comments")
    public ApiResponse<CommentDto> addComment(
            @PathVariable String code,
            @Valid @RequestBody CommentRequest request,
            Principal principal
    ) {
        return ApiResponse.created(userService.addComment(principal.getName(), code, request.content(), request.parentId()));
    }

    @PostMapping("/weather/cities/{code}/sync")
    public ApiResponse<SyncResult> syncCity(@PathVariable String code) {
        return ApiResponse.success(weatherService.syncCity(code));
    }
}
