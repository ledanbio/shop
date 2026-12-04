package org.ledanbio.shop.user.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.ledanbio.shop.user.model.enums.ROLE;

@Schema(name = "AdminUserResponse", description = "Публичные данные пользователя для админки")
public record AdminUserResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "user@example.com") String email,
        @Schema(example = "Иван") String firstName,
        @Schema(example = "Иванов") String lastName,
        @Schema(example = "USER") ROLE role
) {}
