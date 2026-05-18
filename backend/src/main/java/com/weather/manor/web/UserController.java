package com.weather.manor.web;

import com.weather.manor.common.ApiResponse;
import com.weather.manor.domain.Favorite;
import com.weather.manor.dto.UserDtos.ChangePasswordRequest;
import com.weather.manor.dto.UserDtos.UpdateProfileRequest;
import com.weather.manor.dto.UserDtos.UserDashboard;
import com.weather.manor.dto.UserDtos.UserProfile;
import com.weather.manor.dto.WeatherDtos.FavoritePriorityRequest;
import com.weather.manor.dto.WeatherDtos.FavoriteRequest;
import com.weather.manor.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;

@RestController
@RequestMapping("/api/users/me")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<UserDashboard> dashboard(Principal principal) {
        return ApiResponse.success(userService.dashboard(principal.getName()));
    }

    @PutMapping("/profile")
    public ApiResponse<UserProfile> updateProfile(@RequestBody UpdateProfileRequest request, Principal principal) {
        return ApiResponse.success(userService.updateProfile(principal.getName(), request));
    }

    @PostMapping("/avatar")
    public ApiResponse<UserProfile> updateAvatar(@RequestParam("file") MultipartFile file, Principal principal) {
        return ApiResponse.success(userService.updateAvatar(principal.getName(), file));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@RequestBody ChangePasswordRequest request, Principal principal) {
        userService.changePassword(principal.getName(), request);
        return ApiResponse.success(null);
    }

    @PostMapping("/favorites")
    public ApiResponse<Favorite> addFavorite(@Valid @RequestBody FavoriteRequest request, Principal principal) {
        return ApiResponse.created(userService.addFavorite(principal.getName(), request.cityCode(), request.priority()));
    }

    @PutMapping("/favorites/{cityCode}/priority")
    public ApiResponse<Favorite> updateFavoritePriority(
            @PathVariable String cityCode,
            @RequestBody FavoritePriorityRequest request,
            Principal principal
    ) {
        return ApiResponse.success(userService.updateFavoritePriority(principal.getName(), cityCode, request.priority()));
    }

    @DeleteMapping("/favorites/{cityCode}")
    public ApiResponse<Void> removeFavorite(@PathVariable String cityCode, Principal principal) {
        userService.removeFavorite(principal.getName(), cityCode);
        return ApiResponse.success(null);
    }
}
