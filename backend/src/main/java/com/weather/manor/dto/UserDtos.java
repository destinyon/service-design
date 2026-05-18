package com.weather.manor.dto;

import com.weather.manor.domain.City;
import com.weather.manor.domain.Comment;

import java.time.LocalDateTime;
import java.util.List;

public final class UserDtos {
    private UserDtos() {
    }

    public record UserProfile(
            Long id,
            String username,
            String displayName,
            String email,
            String avatarUrl,
            String role,
            LocalDateTime createdAt
    ) {
    }

    public record FavoriteCity(Long favoriteId, City city, Integer priority, LocalDateTime createdAt) {
    }

    public record UserDashboard(UserProfile profile, List<FavoriteCity> favorites, List<Comment> comments) {
    }

    public record UpdateProfileRequest(String displayName, String email) {
    }

    public record ChangePasswordRequest(String oldPassword, String newPassword) {
    }
}
