package com.transcriber.uploads;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.util.UUID;

@Service
public class StorageService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StorageService.class);

    @Value("${storage.local.path:${java.io.tmpdir}/transcriber-uploads}")
    private String uploadPath;

    public String upload(MultipartFile file, String key) {
        try {
            Path dir = Paths.get(uploadPath);
            Files.createDirectories(dir);
            Path dest = dir.resolve(key);
            Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);
            log.info("Uploaded file to local storage: {}", dest);
            return key;
        } catch (IOException e) {
            log.error("Failed to upload file", e);
            throw new RuntimeException("Failed to upload file: " + e.getMessage(), e);
        }
    }

    public InputStream download(String key) {
        try {
            Path file = Paths.get(uploadPath).resolve(key);
            log.info("Downloading file from local storage: {}", file);
            return Files.newInputStream(file);
        } catch (IOException e) {
            log.error("Failed to download file: {}", key, e);
            throw new RuntimeException("File not found: " + key, e);
        }
    }

    public void delete(String key) {
        try {
            Path file = Paths.get(uploadPath).resolve(key);
            Files.deleteIfExists(file);
            log.info("Deleted file from local storage: {}", key);
        } catch (IOException e) {
            log.warn("Failed to delete file: {}", key, e);
        }
    }

    public String generateKey(String originalFilename) {
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        return UUID.randomUUID() + ext;
    }

    public String getDownloadUrl(String key) {
        return "/api/files/" + key;
    }
}
