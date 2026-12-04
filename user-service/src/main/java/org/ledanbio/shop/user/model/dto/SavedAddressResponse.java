package org.ledanbio.shop.user.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SavedAddressResponse", description = "Сохранённый адрес доставки")
public record SavedAddressResponse(Long id, String name, String address, String phone, boolean defaultAddress) {}
