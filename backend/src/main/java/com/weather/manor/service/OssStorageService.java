package com.weather.manor.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import com.weather.manor.common.BusinessException;
import com.weather.manor.config.OssProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@Service
public class OssStorageService {
    private static final long MAX_AVATAR_BYTES = 2 * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final OssProperties properties;

    public OssStorageService(OssProperties properties) {
        this.properties = properties;
    }

    public String uploadAvatar(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "头像文件不能为空");
        }
        if (file.getSize() > MAX_AVATAR_BYTES) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "头像文件不能超过 2MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "只支持 JPG、PNG、WEBP 或 GIF 头像");
        }
        ensureConfigured();

        String objectKey = normalizedPrefix() + userId + "-" + UUID.randomUUID() + extension(contentType);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        metadata.setContentType(contentType);

        OSS client = new OSSClientBuilder().build(properties.getEndpoint(), properties.getAccessKeyId(), properties.getAccessKeySecret());
        try {
            client.putObject(properties.getBucket(), objectKey, file.getInputStream(), metadata);
            return "https://" + properties.getBucket() + "." + properties.getEndpoint() + "/" + objectKey;
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "头像文件读取失败");
        } catch (RuntimeException ex) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "头像上传失败");
        } finally {
            client.shutdown();
        }
    }

    private void ensureConfigured() {
        if (isBlank(properties.getEndpoint()) || isBlank(properties.getBucket())
                || isBlank(properties.getAccessKeyId()) || isBlank(properties.getAccessKeySecret())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "OSS 尚未配置");
        }
    }

    private String normalizedPrefix() {
        String prefix = properties.getAvatarPrefix();
        if (isBlank(prefix)) return "avatar/";
        return prefix.endsWith("/") ? prefix : prefix + "/";
    }

    private String extension(String contentType) {
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
