package com.weather.manor.service;

import com.weather.manor.common.BusinessException;
import com.weather.manor.domain.*;
import com.weather.manor.dto.CommentDto;
import com.weather.manor.dto.UserDtos.FavoriteCity;
import com.weather.manor.dto.UserDtos.ChangePasswordRequest;
import com.weather.manor.dto.UserDtos.UpdateProfileRequest;
import com.weather.manor.dto.UserDtos.UserDashboard;
import com.weather.manor.dto.UserDtos.UserProfile;
import com.weather.manor.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class UserService {
    private final UserAccountRepository userAccountRepository;
    private final CityRepository cityRepository;
    private final FavoriteRepository favoriteRepository;
    private final CommentRepository commentRepository;
    private final PasswordEncoder passwordEncoder;
    private final OssStorageService ossStorageService;
    private final CommentDtoMapper commentDtoMapper;

    public UserService(
            UserAccountRepository userAccountRepository,
            CityRepository cityRepository,
            FavoriteRepository favoriteRepository,
            CommentRepository commentRepository,
            PasswordEncoder passwordEncoder,
            OssStorageService ossStorageService,
            CommentDtoMapper commentDtoMapper
    ) {
        this.userAccountRepository = userAccountRepository;
        this.cityRepository = cityRepository;
        this.favoriteRepository = favoriteRepository;
        this.commentRepository = commentRepository;
        this.passwordEncoder = passwordEncoder;
        this.ossStorageService = ossStorageService;
        this.commentDtoMapper = commentDtoMapper;
    }

    public UserAccount currentUser(String username) {
        return userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "登录状态已失效"));
    }

    public UserDashboard dashboard(String username) {
        UserAccount user = currentUser(username);
        List<FavoriteCity> favorites = favoriteRepository.findByUserIdOrderByPriorityDescCreatedAtDesc(user.getId()).stream()
                .map(favorite -> new FavoriteCity(
                        favorite.getId(),
                        cityRepository.findById(favorite.getCityCode()).orElse(null),
                        favorite.getPriority(),
                        favorite.getCreatedAt()
                ))
                .toList();
        return new UserDashboard(profile(user), favorites, commentRepository.findByUserIdOrderByCreatedAtDesc(user.getId()));
    }

    public UserProfile profile(UserAccount user) {
        return new UserProfile(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getRole().name(),
                user.getCreatedAt()
        );
    }

    @Transactional
    public UserProfile updateProfile(String username, UpdateProfileRequest request) {
        UserAccount user = currentUser(username);
        String displayName = request.displayName() == null ? "" : request.displayName().trim();
        String email = request.email() == null ? "" : request.email().trim();
        if (displayName.length() < 2 || displayName.length() > 64) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "昵称长度需为 2 到 64 个字符");
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "邮箱格式不正确");
        }
        user.setDisplayName(displayName);
        user.setEmail(email);
        return profile(userAccountRepository.save(user));
    }

    @Transactional
    public UserProfile updateAvatar(String username, MultipartFile file) {
        UserAccount user = currentUser(username);
        user.setAvatarUrl(ossStorageService.uploadAvatar(file, user.getId()));
        return profile(userAccountRepository.save(user));
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        UserAccount user = currentUser(username);
        if (request.oldPassword() == null || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "原密码不正确");
        }
        if (request.newPassword() == null || request.newPassword().length() < 6 || request.newPassword().length() > 64) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "新密码长度需为 6 到 64 个字符");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userAccountRepository.save(user);
    }

    @Transactional
    public Favorite addFavorite(String username, String cityCode, Integer priority) {
        UserAccount user = currentUser(username);
        cityRepository.findById(cityCode).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "城市不存在"));
        return favoriteRepository.findByUserIdAndCityCode(user.getId(), cityCode).orElseGet(() -> {
            Favorite favorite = new Favorite();
            favorite.setUserId(user.getId());
            favorite.setCityCode(cityCode);
            favorite.setPriority(normalizePriority(priority));
            return favoriteRepository.save(favorite);
        });
    }

    @Transactional
    public Favorite updateFavoritePriority(String username, String cityCode, Integer priority) {
        UserAccount user = currentUser(username);
        Favorite favorite = favoriteRepository.findByUserIdAndCityCode(user.getId(), cityCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "尚未收藏该城市"));
        favorite.setPriority(normalizePriority(priority));
        return favoriteRepository.save(favorite);
    }

    @Transactional
    public void removeFavorite(String username, String cityCode) {
        UserAccount user = currentUser(username);
        favoriteRepository.deleteByUserIdAndCityCode(user.getId(), cityCode);
    }

    @Transactional
    public CommentDto addComment(String username, String cityCode, String content, Long parentId) {
        UserAccount user = currentUser(username);
        cityRepository.findById(cityCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "城市不存在"));
        Comment comment = new Comment();
        if (parentId != null) {
            Comment parent = commentRepository.findById(parentId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "回复的评论不存在"));
            if (!parent.getCityCode().equals(cityCode)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "不能跨城市回复评论");
            }
            Long rootParentId = parent.getParentId() == null ? parent.getId() : parent.getParentId();
            comment.setParentId(rootParentId);
            comment.setReplyToId(parent.getId());
            comment.setReplyToUsername(parent.getUsername());
            comment.setReplyToContent(summary(parent.getContent()));
        }
        comment.setUserId(user.getId());
        comment.setUsername(user.getUsername());
        comment.setCityCode(cityCode);
        comment.setContent(content.trim());
        return commentDtoMapper.toDto(commentRepository.save(comment));
    }

    private String summary(String content) {
        if (content == null) return "";
        String normalized = content.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 80 ? normalized : normalized.substring(0, 80);
    }

    private int normalizePriority(Integer priority) {
        if (priority == null) return 0;
        return Math.max(0, Math.min(priority, 999));
    }
}
