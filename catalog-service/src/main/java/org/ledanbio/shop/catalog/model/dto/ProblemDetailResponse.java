package org.ledanbio.shop.catalog.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import java.time.Instant;
import java.util.Map;

@Schema(description = "RFC 7807 problem details response")
public record ProblemDetailResponse(
        @Schema(description = "URI identifying the problem type")
        URI type,
        @Schema(description = "Short, human-readable summary")
        String title,
        @Schema(description = "HTTP status code")
        int status,
        @Schema(description = "Human-readable explanation specific to this occurrence")
        String detail,
        @Schema(description = "URI identifying the specific occurrence")
        URI instance,
        @Schema(description = "Timestamp when error occurred")
        Instant timestamp,
        @Schema(description = "Additional error context or validation errors")
        Map<String, Object> properties
) {
}
