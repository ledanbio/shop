package org.ledanbio.shop.user.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.model.enums.ROLE;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;

/**
 * Trusts identity headers forwarded by the api-gateway:
 * {@code X-User-Id}, {@code X-User-Email}, {@code X-User-Roles}.
 *
 * <p>This is the gateway-service contract (plan step 4). The service must not be
 * reachable directly by clients; in docker-compose only the gateway publishes a port.
 * Standalone mode (tests / local dev) is still covered by
 * {@code JwtAuthenticationFilter}.</p>
 */
@Slf4j
@Component
public class GatewayTrustFilter extends OncePerRequestFilter {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_EMAIL = "X-User-Email";
    public static final String HEADER_USER_ROLES = "X-User-Roles";

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String userId = request.getHeader(HEADER_USER_ID);
            String email = request.getHeader(HEADER_USER_EMAIL);
            String roles = request.getHeader(HEADER_USER_ROLES);

            if (userId != null && !userId.isBlank() && email != null && !email.isBlank()) {
                User principal = User.builder()
                        .id(Long.valueOf(userId.trim()))
                        .email(email.trim())
                        .role(parseRole(roles))
                        .build();
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.debug("Gateway-authenticated principal: {} (id={})", email, userId);
            }
        }

        filterChain.doFilter(request, response);
    }

    private ROLE parseRole(String rolesHeader) {
        if (rolesHeader == null || rolesHeader.isBlank()) {
            return ROLE.USER;
        }
        Optional<String> first = Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .map(role -> role.replace("ROLE_", ""))
                .filter(role -> !role.isBlank())
                .findFirst();
        if (first.isEmpty()) {
            return ROLE.USER;
        }
        try {
            return ROLE.valueOf(first.get());
        } catch (IllegalArgumentException e) {
            return ROLE.USER;
        }
    }
}
