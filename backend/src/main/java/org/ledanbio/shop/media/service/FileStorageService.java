package org.ledanbio.shop.media.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import java.util.Set;
import java.util.Arrays;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FileStorageService {

    @Value("${app.upload.local-path}")
    private String uploadPath;

    @Value("${app.upload.allowed-types}")
    private String allowedTypes;

    @Value("${app.upload.base-url}")
    private String baseUrl;

    @Value("${app.upload.max-file-size:5242880}")
    private long maxFileSize;

    public String storeFile(MultipartFile file) throws IOException {
        validateFile(file);

        // Генерируем уникальное имя, чтобы избежать коллизий
        String extension = getExtension(file.getOriginalFilename());
        String fileName = UUID.randomUUID() + "." + extension;

        Path targetLocation = Paths.get(uploadPath).resolve(fileName);

        // Создаем директорию если не существует
        Files.createDirectories(targetLocation.getParent());

        // Копируем файл
        Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

        log.info("Файл сохранен: {}", targetLocation);
        return baseUrl + "/" + fileName;
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Файл пуст");
        }

        if (file.getSize() > maxFileSize) {
            throw new IllegalArgumentException("Размер файла превышает допустимый лимит");
        }

        String contentType = file.getContentType();
        Set<String> allowed = Arrays.stream(allowedTypes.split(","))
                .map(String::trim)
                .filter(type -> !type.isBlank())
                .collect(Collectors.toUnmodifiableSet());
        if (contentType == null || !allowed.contains(contentType)) {
            throw new IllegalArgumentException(
                    "Неподдерживаемый тип файла: " + contentType + ". Разрешены: " + allowedTypes);
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "jpg";
        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        return switch (extension) {
            case "jpeg", "jpg", "png", "webp", "gif" -> extension;
            default -> "jpg";
        };
    }
}
