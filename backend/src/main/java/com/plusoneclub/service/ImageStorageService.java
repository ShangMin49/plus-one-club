package com.plusoneclub.service;

import com.plusoneclub.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * 圖片磁碟儲存服務，負責安全寫入、讀取與刪除檔案並防範 Path Traversal。
 */
@Service
public class ImageStorageService {

    private final Path rootDir;

    public ImageStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * 將上傳圖片以系統產生的安全檔名（uuid.ext）寫入磁碟。
     */
    public String store(MultipartFile file, String extension) {
        String storageFilename = UUID.randomUUID() + "." + extension;
        Path targetPath = resolveSafePath(storageFilename);
        try {
            Files.createDirectories(rootDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return storageFilename;
        } catch (IOException ex) {
            throw new UncheckedIOException("無法寫入圖片檔案至磁碟", ex);
        }
    }

    /**
     * 依安全檔名載入磁碟上的圖片資源。
     */
    public Resource loadAsResource(String storageFilename) {
        Path filePath = resolveSafePath(storageFilename);
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath) || !Files.isReadable(filePath)) {
            throw ApiException.imageNotFound();
        }
        return new FileSystemResource(filePath);
    }

    /**
     * 複製既有磁碟圖片為獨立的新檔案，回傳新的安全檔名。
     */
    public String copy(String sourceStorageFilename) {
        Path sourcePath = resolveSafePath(sourceStorageFilename);
        if (!Files.exists(sourcePath) || !Files.isRegularFile(sourcePath)) {
            throw ApiException.imageNotFound();
        }
        int dotIndex = sourceStorageFilename.lastIndexOf('.');
        String extension = dotIndex >= 0 && dotIndex < sourceStorageFilename.length() - 1
                ? sourceStorageFilename.substring(dotIndex + 1)
                : "bin";
        String targetFilename = UUID.randomUUID() + "." + extension;
        Path targetPath = resolveSafePath(targetFilename);
        try {
            Files.createDirectories(rootDir);
            Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
            return targetFilename;
        } catch (IOException ex) {
            throw new UncheckedIOException("無法複製磁碟圖片檔案", ex);
        }
    }

    /**
     * 依安全檔名刪除磁碟上的圖片檔案（若不存在則忽略）。
     */
    public void delete(String storageFilename) {
        Path filePath = resolveSafePath(storageFilename);
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            throw new UncheckedIOException("無法刪除磁碟圖片檔案", ex);
        }
    }

    private Path resolveSafePath(String storageFilename) {
        if (storageFilename == null || storageFilename.isBlank()
                || storageFilename.contains("/")
                || storageFilename.contains("\\")
                || storageFilename.contains("..")) {
            throw ApiException.imageNotFound();
        }
        Path resolved = rootDir.resolve(storageFilename).normalize();
        if (!resolved.startsWith(rootDir) || !rootDir.equals(resolved.getParent())) {
            throw ApiException.imageNotFound();
        }
        return resolved;
    }
}
