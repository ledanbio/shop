package org.ledanbio.shop.review.config;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.review.security.GatewayTrustFilter;
import org.ledanbio.shop.review.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * review-service security (plan step 8):
 * <ul>
 *   <li>{@link GatewayTrustFilter} trusts {@code X-User-*} headers forwarded by the api-gateway.</li>
 *   <li>{@link JwtAuthenticationFilter} remains as a stateless fallback for standalone
 *       operation (tests, local dev).</li>
 *   <li>Public review listing (GET /api/v1/products/{id}/reviews) is readable without
 *       authentication; writing requires a user; admin endpoints require the ADMIN role.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final GatewayTrustFilter gatewayTrustFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Public: read approved reviews for a product. AntPathRequestMatcher
                        // guarantees plain Ant matching (Spring Security 6's MvcRequestMatcher
                        // resolves `**` against controller mappings and can skip this route).
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/products/*/reviews", HttpMethod.GET.name()))
                        .permitAll()
                        // Admin-only endpoints
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        // Documentation and health
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(gatewayTrustFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}