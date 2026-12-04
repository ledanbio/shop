package org.ledanbio.shop.user.service;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.user.model.dto.AuthResponse;
import org.ledanbio.shop.user.model.dto.LoginRequest;
import org.ledanbio.shop.user.model.dto.RegisterRequest;
import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.model.enums.ROLE;
import org.ledanbio.shop.user.repository.UserRepository;
import org.ledanbio.shop.user.security.JwtService;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class AuthService {

    /**
     * Claims embedded into access tokens so the API gateway and downstream
     * services can resolve the caller without a database lookup on every request.
     */
    private Map<String, Object> accessClaims(User user) {
        return Map.of(
                "uid", user.getId(),
                "roles", List.of("ROLE_" + user.getRole().name()));
    }

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;

    private final RedisTemplate<String, String> redisTemplate;

    private static final String BLACKLIST_PREFIX = "jwt:blacklist:";
    private static final String REFRESH_PREFIX = "jwt:refresh:";
    private static final String CONSUME_REFRESH_SCRIPT = "local value = redis.call('GET', KEYS[1]); " +
            "if value then redis.call('DEL', KEYS[1]); return 1; end; return 0;";


    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Регистрация нового пользователя: {}", request.getEmail());

        // Проверка существования пользователя
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Пользователь с таким email уже существует");
        }

        // Создание пользователя
        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(ROLE.USER)
                .build();

        User savedUser = userRepository.save(user);
        log.info("Пользователь успешно зарегистрирован: {}", savedUser.getEmail());

        // Генерация токенов
        UserDetails userDetails = userDetailsService.loadUserByUsername(savedUser.getEmail());
        String accessToken = jwtService.generateToken(accessClaims(savedUser), userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);
        storeRefreshToken(refreshToken, savedUser.getEmail());

        return AuthResponse.builder()
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .firstName(savedUser.getFirstName())
                .lastName(savedUser.getLastName())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    public AuthResponse login(@Valid LoginRequest request) {
        log.info("Аутентификация пользователя: {}", request.getEmail());

        // Аутентификация
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        // Загрузка пользователя
        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));

        // Генерация токенов
        String accessToken = jwtService.generateToken(accessClaims(user), userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);
        storeRefreshToken(refreshToken, user.getEmail());

        log.info("Пользователь успешно аутентифицирован: {}", request.getEmail());

        return AuthResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    public AuthResponse refreshToken(String refreshToken) {
        log.info("Обновление access токена");

        if (refreshToken == null || refreshToken.isBlank() || !jwtService.isRefreshToken(refreshToken)) {
            throw new IllegalArgumentException("Невалидный refresh токен");
        }

        String email = jwtService.extractUsername(refreshToken);
        UserDetails userDetails = userDetailsService.loadUserByUsername(email);

        if (!jwtService.isTokenValid(refreshToken, userDetails) || !consumeRefreshToken(refreshToken, email)) {
            throw new IllegalArgumentException("Невалидный refresh токен");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));

        String newAccessToken = jwtService.generateToken(accessClaims(user), userDetails);
        String newRefreshToken = jwtService.generateRefreshToken(userDetails);
        storeRefreshToken(newRefreshToken, email);

        return AuthResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .build();
    }

    private void storeRefreshToken(String token, String email) {
        long ttlSeconds = Math.max(1, jwtService.extractExpiration(token).getTime() / 1000 - System.currentTimeMillis() / 1000);
        redisTemplate.opsForValue().set(refreshKey(token), email, ttlSeconds, TimeUnit.SECONDS);
    }

    private boolean consumeRefreshToken(String token, String expectedEmail) {
        Long consumed = redisTemplate.execute(
                new DefaultRedisScript<>(CONSUME_REFRESH_SCRIPT, Long.class),
                List.of(refreshKey(token)), expectedEmail);
        return Long.valueOf(1).equals(consumed);
    }

    private String refreshKey(String token) {
        return REFRESH_PREFIX + sha256(token);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен", exception);
        }
    }

    public void logout(String token) {
        if (token == null || token.isEmpty()) {
            throw new IllegalArgumentException("Токен не предоставлен");
        }

        try {
            Date expiration = jwtService.extractExpiration(token);

            // Вычисляем сколько секунд осталось до истечения
            long secondsUntilExpiration = (expiration.getTime() - System.currentTimeMillis()) / 1000;

            if (secondsUntilExpiration > 0) {
                String key = BLACKLIST_PREFIX + token;
                redisTemplate.opsForValue().set(key, "revoked", secondsUntilExpiration, TimeUnit.SECONDS);

                log.debug("Токен добавлен в blacklist. TTL: {} сек.", secondsUntilExpiration);
            }
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            log.debug("Попытка логаута с истекшим токеном");
        }
    }
}
