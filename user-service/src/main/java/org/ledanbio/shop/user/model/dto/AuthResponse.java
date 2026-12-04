package org.ledanbio.shop.user.model.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    @Schema(description = "Идентификатор пользователя", example = "1")
    private Long userId;
    @Schema(description = "Email пользователя", example = "user@example.com")
    private String email;
    @Schema(description = "Имя пользователя", example = "Иван")
    private String firstName;
    @Schema(description = "Фамилия пользователя", example = "Иванов")
    private String lastName;
    @Schema(description = "Access JWT токен")
    private String accessToken;
    @Schema(description = "Refresh JWT токен")
    private String refreshToken;
    @Schema(description = "Тип токена", example = "Bearer")
    @Builder.Default
    private String tokenType = "Bearer";
}
