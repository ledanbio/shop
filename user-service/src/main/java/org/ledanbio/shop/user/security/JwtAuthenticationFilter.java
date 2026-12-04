package org.ledanbio.shop.user.security;

import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.model.enums.ROLE;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Stateless JWT validation: the principal is rebuilt from token claims
 * ({@code sub}, {@code uid}, {@code roles}), so no {@code UserRepository}
 * lookup is needed on every request.
 *
 * <p>When the API gateway already authenticated the request and forwarded
 * {@code X-User-*} headers, {@link GatewayTrustFilter} sets the authentication
 * and this filter only enforces the Redis blacklist.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String BLACKLIST_PREFIX = "jwt:blacklist:";

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7);

        if (Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + jwt))) {
            log.warn("Запрос с аннулированным токеном: {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Token has been revoked\"}");
            return;
        }

        try {
            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                String email = jwtService.extractUsername(jwt);
                Long userId = jwtService.extractUserId(jwt);
                if (email != null && !jwtService.isTokenExpired(jwt)) {
                    User principal = buildPrincipal(email, userId, jwtService.extractRoles(jwt));
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    principal, null, principal.getAuthorities()
                            );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (ExpiredJwtException e) {
            log.debug("Access JWT истёк для {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"title\":\"Token expired\",\"status\":401,\"detail\":\"Access token expired\"}");
            return;
        } catch (Exception e) {
            log.warn("Некорректный JWT для {}: {}", request.getRequestURI(), e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"title\":\"Invalid token\",\"status\":401,\"detail\":\"JWT token is invalid\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private User buildPrincipal(String email, Long userId, List<String> roles) {
        ROLE role = roles.stream()
                .map(roleName -> roleName.replace("ROLE_", ""))
                .filter(roleName -> !roleName.isBlank())
                .findFirst()
                .map(this::parseRole)
                .orElse(ROLE.USER);
        return User.builder()
                .id(userId)
                .email(email)
                .role(role)
                .build();
    }

    private ROLE parseRole(String name) {
        try {
            return ROLE.valueOf(name);
        } catch (IllegalArgumentException e) {
            return ROLE.USER;
        }
    }
}
