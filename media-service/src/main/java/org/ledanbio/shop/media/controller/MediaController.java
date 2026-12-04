package org.ledanbio.shop.media.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.media.service.FileStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "Media", description = "Управление загрузкой и раздачей файлов")
public class MediaController {

    private final FileStorageService fileStorageService;

    @PostMapping("/internal/media/upload")
    @Operation(summary = "Внутренний эндпоинт загрузки файлов")
    public ResponseEntity<Map<String, String>> internalUpload(@RequestParam("file") MultipartFile file) throws IOException {
        String url = fileStorageService.storeFile(file);
        return ResponseEntity.ok(Map.of("imageUrl", url));
    }

    @PostMapping("/api/v1/media/upload")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Публичный API загрузки файлов для администраторов")
    public ResponseEntity<Map<String, String>> adminUpload(@RequestParam("file") MultipartFile file) throws IOException {
        String url = fileStorageService.storeFile(file);
        return ResponseEntity.ok(Map.of("imageUrl", url));
    }
}
