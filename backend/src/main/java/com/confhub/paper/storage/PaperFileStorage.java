package com.confhub.paper.storage;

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
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;

@Component
public class PaperFileStorage {

    private final Path root;

    public PaperFileStorage(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建上传目录: " + root, e);
        }
    }

    public String store(long paperId, MultipartFile file, String extension) throws IOException {
        Path directory = root.resolve("papers").resolve(String.valueOf(paperId)).normalize();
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

    public void deletePaperDirectory(long paperId) {
        Path directory = root.resolve("papers").resolve(String.valueOf(paperId)).normalize();
        if (!directory.startsWith(root) || !Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // 忽略单个文件删除失败
                }
            });
        } catch (IOException ignored) {
            // 忽略目录清理失败
        }
    }
}
