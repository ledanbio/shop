package org.ledanbio.shop.user.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(name = "SavedAddressRequest", description = "Сохранённый адрес доставки")
public record SavedAddressRequest(
        @NotBlank @Size(max = 50) String name,
        @NotBlank @Size(max = 1000) String address,
        @Size(max = 30) @Pattern(regexp = "^$|^[+0-9() .-]{7,30}$") String phone,
        boolean defaultAddress
) {}
