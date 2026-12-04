package org.ledanbio.shop.media.config;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.media.security.InternalJwtAuthenticationFilter;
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
                        // Public uploaded media access
                        .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
                        // Internal microservice upload endpoint
                        .requestMatchers("/internal/**").hasRole("INTERNAL")
                        // Admin-only direct upload endpoint
                        .requestMatchers("/api/v1/media/**").hasRole("ADMIN")
                        // Docs and Actuator
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(gatewayTrustFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(internalJwtAuthenticationFilter, AuthorizationFilter.class);

        return http.build();
    }
}
