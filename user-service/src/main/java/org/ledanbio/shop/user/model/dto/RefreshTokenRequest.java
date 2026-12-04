package org.ledanbio.shop.user.model.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshTokenRequest {

    @Schema(description = "Refresh JWT токен", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Refresh токен обязателен")
    private String refreshToken;
}
