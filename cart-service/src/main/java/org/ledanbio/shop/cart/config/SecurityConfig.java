package org.ledanbio.shop.cart.config;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.cart.security.InternalJwtAuthenticationFilter;
import org.ledanbio.shop.cart.security.GatewayTrustFilter;
import org.ledanbio.shop.cart.security.JwtAuthenticationFilter;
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
 * cart-service security (plan step 6):
 * <ul>
 *   <li>{@link GatewayTrustFilter} trusts {@code X-User-*} headers forwarded by the api-gateway.</li>
 *   <li>{@link JwtAuthenticationFilter} remains as a stateless fallback for standalone
 *       operation (tests, local dev).</li>
 *   <li>Internal endpoints ({@code /internal/**}) are reachable only from other
 *       services in the docker network (order-service clears the cart after checkout).</li>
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
                        // Internal endpoints for inter-service communication (order-service etc.)
                        .requestMatchers("/internal/**").hasRole("INTERNAL")
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(gatewayTrustFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(internalJwtAuthenticationFilter, AuthorizationFilter.class);

        return http.build();
    }
}
