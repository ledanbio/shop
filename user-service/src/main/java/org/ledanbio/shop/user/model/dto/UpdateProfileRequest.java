package org.ledanbio.shop.user.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateProfileRequest", description = "Данные для изменения профиля")
public record UpdateProfileRequest(
        @NotBlank @Size(min = 2, max = 50) String firstName,
        @NotBlank @Size(min = 2, max = 50) String lastName,
        @Size(max = 30) @Pattern(regexp = "^$|^[+0-9() .-]{7,30}$") String phone
) {}
