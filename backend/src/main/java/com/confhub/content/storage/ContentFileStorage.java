package com.confhub.content.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * 会议内容文件存储：uploads/content/{category}/uuid.ext。
 * 只允许固定分类，防止路径穿越。
 */
@Component
public class ContentFileStorage {

    private static final Set<String> CATEGORIES =
            Set.of("materials", "notices", "reports", "organizers", "experts");

    private final Path root;

    public ContentFileStorage(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("content");
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建内容上传目录: " + root, e);
        }
    }

    public String store(String category, MultipartFile file, String extension) throws IOException {
        requireCategory(category);
        Path directory = root.resolve(category).normalize();
        if (!directory.startsWith(root)) {
            throw new IOException("非法存储路径");
        }
        Files.createDirectories(directory);

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path target = directory.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("非法存储路径");
        }
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return root.relativize(target).toString().replace('\\', '/');
    }

    public Resource load(String relativePath) throws IOException {
        Path path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            throw new IOException("文件不存在");
        }
        return new PathResource(path);
    }

    public void delete(String relativePath) {
        if (relativePath == null) {
            return;
        }
        Path path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // 文件清理失败不影响数据库状态
        }
    }

    private void requireCategory(String category) {
        if (category == null || !CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("不支持的内容分类: " + category);
        }
    }
}
