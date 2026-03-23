package com.enterprise.cms.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service @Slf4j
public class FileStorageService {

    @Value("${app.upload.dir}") private String uploadDir;

    private static final long MAX = 5 * 1024 * 1024;
    private static final Set<String> ALLOWED = Set.of("image/jpeg","image/png","image/gif","image/webp");

    public String store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;
        if (file.getSize() > MAX) throw new RuntimeException("File exceeds 5 MB");
        if (!ALLOWED.contains(file.getContentType()))
            throw new RuntimeException("Only image files are allowed");

        Path dir = Paths.get(uploadDir).toAbsolutePath();
        Files.createDirectories(dir);
        String ext = getExt(file.getOriginalFilename());
        String name = UUID.randomUUID() + ext;
        Files.copy(file.getInputStream(), dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + name;
    }

    private String getExt(String fn) {
        if (fn == null) return ".jpg";
        int dot = fn.lastIndexOf('.');
        return dot > 0 ? fn.substring(dot) : ".jpg";
    }
}
