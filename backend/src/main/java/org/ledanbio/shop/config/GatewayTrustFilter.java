package org.ledanbio.shop.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.common.security.AuthenticatedUser;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Trusts identity headers forwarded by the api-gateway:
 * {@code X-User-Id}, {@code X-User-Email}, {@code X-User-Roles}.
 *
 * <p>This is the gateway-monolith contract (plan step 4). Since user-service
 * was extracted, the monolith no longer owns the users table and resolves the
 * caller purely from these headers (or from stateless JWT claims in
 * standalone mode). The monolith must not be reachable directly by clients;
 * in docker-compose only the gateway publishes a port.</p>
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
                List<String> roleList = parseRoles(roles);
                AuthenticatedUser principal = new AuthenticatedUser(
                        Long.valueOf(userId.trim()), email.trim(), roleList);
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                principal, null,
                                roleList.stream().map(SimpleGrantedAuthority::new).toList());
                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.debug("Gateway-authenticated principal: {} (id={})", email, userId);
            }
        }

        filterChain.doFilter(request, response);
    }

    private List<String> parseRoles(String rolesHeader) {
        if (rolesHeader == null || rolesHeader.isBlank()) {
            return List.of("ROLE_USER");
        }
        List<String> roles = Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .filter(role -> !role.isBlank())
                .toList();
        return roles.isEmpty() ? List.of("ROLE_USER") : roles;
    }
}
