package com.weather.manor.dto;

import java.time.LocalDateTime;

public record CommentDto(
    Long id,
    Long userId,
    String username,
    String avatarUrl,
    String cityCode,
    Long parentId,
    Long replyToId,
    String replyToUsername,
    String replyToContent,
    String content,
    LocalDateTime createdAt
) {}
