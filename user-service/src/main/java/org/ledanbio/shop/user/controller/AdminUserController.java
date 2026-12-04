package org.ledanbio.shop.user.controller;

import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.ledanbio.shop.user.model.dto.AdminUserResponse;
import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.service.AdminUserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin users", description = "Назначение и удаление администраторов")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    @Operation(summary = "Получить пользователей")
    @ApiResponse(responseCode = "200", description = "Список пользователей успешно возвращён")
    public List<AdminUserResponse> getUsers() {
        return adminUserService.getUsers();
    }

    @PostMapping("/{id}/promote")
    @Operation(summary = "Назначить администратора")
    @ApiResponse(responseCode = "200", description = "Пользователь назначен администратором и возвращён")
    public AdminUserResponse promote(@PathVariable Long id) {
        return adminUserService.promote(id);
    }

    @PostMapping("/{id}/demote")
    @Operation(summary = "Снять роль администратора")
    @ApiResponse(responseCode = "200", description = "Роль изменена, пользователь возвращён")
    public AdminUserResponse demote(@PathVariable Long id, @AuthenticationPrincipal User currentAdmin) {
        return adminUserService.demote(id, currentAdmin);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить пользователя")
    @ApiResponse(responseCode = "204", description = "Пользователь удалён")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal User currentAdmin) {
        adminUserService.delete(id, currentAdmin);
    }
}
