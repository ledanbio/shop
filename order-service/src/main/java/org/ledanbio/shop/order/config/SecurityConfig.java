package org.ledanbio.shop.order.config;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.order.security.InternalJwtAuthenticationFilter;
import org.ledanbio.shop.order.security.GatewayTrustFilter;
import org.ledanbio.shop.order.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * order-service security (plan step 7):
 * <ul>
 *   <li>{@link GatewayTrustFilter} trusts {@code X-User-*} headers forwarded by the api-gateway.</li>
 *   <li>{@link JwtAuthenticationFilter} remains as a stateless fallback for standalone
 *       operation (tests, local dev).</li>
 *   <li>Internal endpoints ({@code /internal/**}) are reachable only from other
 *       services in the docker network (review-service verifies delivered orders
 *       through {@code GET /internal/orders/delivered}).</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final GatewayTrustFilter gatewayTrustFilter;
    private final InternalJwtAuthenticationFilter internalJwtAuthenticationFilter;

    @Bean
    public FilterRegistrationBean<InternalJwtAuthenticationFilter> disableServletRegistration(
            InternalJwtAuthenticationFilter filter) {
        FilterRegistrationBean<InternalJwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Admin-only endpoints
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        // Internal endpoints for inter-service communication
                        .requestMatchers("/internal/**").hasRole("INTERNAL")
                        // Documentation and health
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(gatewayTrustFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(internalJwtAuthenticationFilter, AuthorizationFilter.class);

        return http.build();
    }
}
