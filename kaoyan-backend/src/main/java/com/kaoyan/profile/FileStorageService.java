package com.kaoyan.profile;

import com.kaoyan.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 本地头像存储：保存到 app.upload.dir/avatars，数据库只保存 /uploads/avatars/xxx 路径。
 */
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final Path rootDir;
    private final long maxBytes;

    public FileStorageService(
            @Value("${app.upload.dir:./uploads}") String uploadDir,
            @Value("${app.upload.max-bytes:2097152}") long maxBytes
    ) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    public String storeAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请选择要上传的头像图片");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "头像图片不能超过2MB");
        }

        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "仅支持 JPG、PNG、WEBP 格式的图片");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()
                && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "上传的文件不是图片");
        }

        try {
            Path avatarDir = rootDir.resolve("avatars").normalize();
            Files.createDirectories(avatarDir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = avatarDir.resolve(filename).normalize();
            if (!target.startsWith(avatarDir)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "头像保存路径不合法");
            }
            file.transferTo(target.toFile());
            return "/uploads/avatars/" + filename;
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "头像保存失败，请稍后重试");
        }
    }

    /**
     * 只清理本系统 avatars 目录下的旧头像，外部 URL 直接忽略。
     */
    public void deleteAvatarIfLocal(String avatarUrl) {
        if (avatarUrl == null || !avatarUrl.startsWith("/uploads/avatars/")) {
            return;
        }
        String filename = avatarUrl.substring("/uploads/avatars/".length());
        if (filename.isBlank() || filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
            return;
        }
        try {
            Path avatarDir = rootDir.resolve("avatars").normalize();
            Path target = avatarDir.resolve(filename).normalize();
            if (target.startsWith(avatarDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // 旧头像清理失败不影响本次更新
        }
    }

    private String extensionOf(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0 || dot == originalFilename.length() - 1) {
            return "";
        }
        return originalFilename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
