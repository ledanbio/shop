package org.ledanbio.shop.catalog.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class InternalJwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtDecoder jwtDecoder;
    private final String expectedAudience;

    public InternalJwtAuthenticationFilter(JwtDecoder jwtDecoder,
                                           @Value("${spring.application.name}") String expectedAudience) {
        this.jwtDecoder = jwtDecoder;
        this.expectedAudience = expectedAudience;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = request.getHeader("X-Internal-Token");
        try {
            if (token == null || token.isBlank()) {
                throw new IllegalArgumentException("Missing X-Internal-Token");
            }
            Jwt jwt = jwtDecoder.decode(token);
            Instant issuedAt = jwt.getIssuedAt();
            Instant expiresAt = jwt.getExpiresAt();
            Instant now = Instant.now();
            if (!"https://shop.internal".equals(jwt.getIssuer() == null ? null : jwt.getIssuer().toString())
                    || jwt.getSubject() == null || !jwt.getAudience().contains(expectedAudience)
                    || issuedAt == null || expiresAt == null
                    || issuedAt.isAfter(now.plusSeconds(5))
                    || expiresAt.isAfter(issuedAt.plusSeconds(60))) {
                throw new IllegalArgumentException("Internal token issuer, subject, or audience is invalid");
            }
            var authentication = new UsernamePasswordAuthenticationToken(
                    "service:" + jwt.getSubject(), token,
                    List.of(new SimpleGrantedAuthority("ROLE_INTERNAL")));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            log.debug("Internal service token accepted for {} from {}", expectedAudience, jwt.getSubject());
        } catch (Exception exception) {
            log.warn("Rejecting internal token: {}", exception.getMessage());
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid internal service token");
            return;
        }
        chain.doFilter(request, response);
    }
}
