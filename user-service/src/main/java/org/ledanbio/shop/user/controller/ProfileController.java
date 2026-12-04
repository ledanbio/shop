package org.ledanbio.shop.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.user.model.dto.ProfileResponse;
import org.ledanbio.shop.user.model.dto.SavedAddressRequest;
import org.ledanbio.shop.user.model.dto.SavedAddressResponse;
import org.ledanbio.shop.user.model.dto.UpdateProfileRequest;
import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.service.ProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@Tag(name = "Profile", description = "Профиль и сохранённые адреса пользователя")
public class ProfileController {
    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "Получить профиль")
    @ApiResponse(responseCode = "200", description = "Профиль успешно возвращён")
    public ProfileResponse get(@AuthenticationPrincipal User user) { return profileService.getProfile(user); }

    @PutMapping
    @Operation(summary = "Изменить профиль")
    @ApiResponse(responseCode = "200", description = "Профиль изменён и возвращён")
    public ProfileResponse update(@AuthenticationPrincipal User user, @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(user, request);
    }

    @GetMapping("/addresses")
    @Operation(summary = "Получить сохранённые адреса")
    @ApiResponse(responseCode = "200", description = "Список адресов успешно возвращён")
    public List<SavedAddressResponse> addresses(@AuthenticationPrincipal User user) { return profileService.getAddresses(user); }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить сохранённый адрес")
    @ApiResponse(responseCode = "201", description = "Адрес создан и возвращён")
    public SavedAddressResponse add(@AuthenticationPrincipal User user, @Valid @RequestBody SavedAddressRequest request) {
        return profileService.addAddress(user, request);
    }

    @PutMapping("/addresses/{id}")
    @Operation(summary = "Изменить сохранённый адрес")
    @ApiResponse(responseCode = "200", description = "Адрес изменён и возвращён")
    public SavedAddressResponse updateAddress(@AuthenticationPrincipal User user, @PathVariable Long id,
                                              @Valid @RequestBody SavedAddressRequest request) {
        return profileService.updateAddress(user, id, request);
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить сохранённый адрес")
    @ApiResponse(responseCode = "204", description = "Адрес удалён")
    public void delete(@AuthenticationPrincipal User user, @PathVariable Long id) { profileService.deleteAddress(user, id); }
}
