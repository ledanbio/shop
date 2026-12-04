package org.ledanbio.shop.common.problemdetails.model.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL) // Не сериализовать null-поля
public class ProblemDetailResponse {

    @Schema(description = "URI типа ошибки")
    private URI type;

    @Schema(description = "Заголовок ошибки", example = "Validation Failed")
    private String title;

    @Schema(description = "HTTP статус", example = "400")
    private int status;

    @Schema(description = "Описание ошибки")
    private String detail;

    @Schema(description = "URI запроса")
    private URI instance;

    @Schema(description = "Дополнительные данные ошибки")
    private Map<String, Object> extensions;

    @Schema(description = "Время ошибки")
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
