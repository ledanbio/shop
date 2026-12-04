package org.ledanbio.shop.user.controller;



import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.user.model.dto.AuthResponse;
import org.ledanbio.shop.user.model.dto.LoginRequest;
import org.ledanbio.shop.user.model.dto.RefreshTokenRequest;
import org.ledanbio.shop.user.model.dto.RegisterRequest;
import org.ledanbio.shop.user.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Регистрация, вход и управление JWT-сессиями")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Регистрация пользователя")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Пользователь создан"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации в формате RFC 7807")})
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(summary = "Вход пользователя")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "JWT-токены выданы"),
            @ApiResponse(responseCode = "401", description = "Неверные учётные данные")})
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Ротация refresh-токена")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Новая пара JWT-токенов возвращена"),
            @ApiResponse(responseCode = "400", description = "Refresh-токен недействителен")})
    public ResponseEntity<AuthResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "Отзыв access-токена")
    @ApiResponse(responseCode = "204", description = "Токен отозван")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String authHeader) {

        String token = authHeader.replace("Bearer ", "");

        authService.logout(token);
        return ResponseEntity.noContent().build();
    }
}
