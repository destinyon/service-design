package com.weather.manor.service;

import com.weather.manor.domain.Comment;
import com.weather.manor.domain.UserAccount;
import com.weather.manor.dto.CommentDto;
import com.weather.manor.repository.UserAccountRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class CommentDtoMapper {
    private final UserAccountRepository userAccountRepository;

    public CommentDtoMapper(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public CommentDto toDto(Comment comment) {
        return toDto(comment, userAccountRepository.findAllById(List.of(comment.getUserId())).stream()
                .collect(Collectors.toMap(UserAccount::getId, Function.identity())));
    }

    public List<CommentDto> toDtos(List<Comment> comments) {
        List<Long> userIds = comments.stream()
                .map(Comment::getUserId)
                .distinct()
                .toList();
        Map<Long, UserAccount> users = userAccountRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        return comments.stream()
                .map(comment -> toDto(comment, users))
                .toList();
    }

    private CommentDto toDto(Comment comment, Map<Long, UserAccount> users) {
        UserAccount user = users.get(comment.getUserId());
        return new CommentDto(
                comment.getId(),
                comment.getUserId(),
                comment.getUsername(),
                user == null ? null : user.getAvatarUrl(),
                comment.getCityCode(),
                comment.getParentId(),
                comment.getReplyToId(),
                comment.getReplyToUsername(),
                comment.getReplyToContent(),
                comment.getContent(),
                comment.getCreatedAt()
        );
    }
}
