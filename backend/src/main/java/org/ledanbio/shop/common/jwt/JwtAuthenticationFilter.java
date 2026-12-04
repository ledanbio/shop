package org.ledanbio.shop.common.jwt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.common.security.AuthenticatedUser;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Stateless JWT validation fallback for standalone operation (tests, local dev):
 * the principal is rebuilt from token claims ({@code sub}, {@code uid},
 * {@code roles}) — no {@code UserRepository} lookup, because the users table
 * is owned by user-service since plan step 4.
 *
 * <p>When the API gateway already authenticated the request and forwarded
 * {@code X-User-*} headers, {@link org.ledanbio.shop.config.GatewayTrustFilter}
 * sets the authentication and this filter is a no-op. Token revocation
 * (Redis blacklist) is enforced by user-service, which owns logout.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(
            @NonNull jakarta.servlet.http.HttpServletRequest request,
            @NonNull jakarta.servlet.http.HttpServletResponse response,
            @NonNull jakarta.servlet.FilterChain filterChain
    ) throws jakarta.servlet.ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7);

        try {
            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                String email = jwtService.extractUsername(jwt);
                Long userId = jwtService.extractUserId(jwt);
                if (email != null && !jwtService.isTokenExpired(jwt)) {
                    List<String> roles = jwtService.extractRoles(jwt);
                    if (roles.isEmpty()) {
                        roles = List.of("ROLE_USER");
                    }
                    AuthenticatedUser principal = new AuthenticatedUser(userId, email, roles);
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    principal, null,
                                    roles.stream().map(SimpleGrantedAuthority::new).toList()
                            );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            log.debug("Access JWT истёк для {}", request.getRequestURI());
            response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"title\":\"Token expired\",\"status\":401,\"detail\":\"Access token expired\"}");
            return;
        } catch (Exception e) {
            log.warn("Некорректный JWT для {}: {}", request.getRequestURI(), e.getMessage());
            response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"title\":\"Invalid token\",\"status\":401,\"detail\":\"JWT token is invalid\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
