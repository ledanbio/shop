package org.ledanbio.shop.user.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ProfileResponse", description = "Профиль пользователя")
public record ProfileResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone
) {}
