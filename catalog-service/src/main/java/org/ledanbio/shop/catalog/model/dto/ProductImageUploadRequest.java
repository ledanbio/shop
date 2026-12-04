package org.ledanbio.shop.catalog.model.dto;

import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class ProductImageUploadRequest {

    @Schema(description = "Изображение товара", type = "string", format = "binary", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Файл обязателен")
    private MultipartFile file;
}
