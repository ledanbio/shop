package org.ledanbio.shop.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.StringJoiner;

/**
 * Gateway JWT validation: validates the Bearer token signature/expiry without any
 * database access, then forwards identity to the routed service via
 * {@code X-User-Id}, {@code X-User-Email} and {@code X-User-Roles} headers.
 * The original {@code Authorization} header is preserved so services can
 * apply their local authorization rules.
 */
@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_EMAIL = "X-User-Email";
    public static final String HEADER_USER_ROLES = "X-User-Roles";

    private final JwtValidator jwtValidator;
    private final PermitAllPaths permitAllPaths;

    public JwtGatewayFilter(JwtValidator jwtValidator, PermitAllPaths permitAllPaths) {
        this.jwtValidator = jwtValidator;
        this.permitAllPaths = permitAllPaths;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String method = request.getMethod() == null ? "" : request.getMethod().name();

        if (permitAllPaths.matches(method, path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing or malformed Authorization header");
        }

        try {
            Claims claims = jwtValidator.parse(authHeader.substring(7));
            StringJoiner roles = new StringJoiner(",");
            jwtValidator.roles(claims).forEach(roles::add);

            ServerHttpRequest mutated = request.mutate()
                    .header(HEADER_USER_ID, String.valueOf(jwtValidator.userId(claims)))
                    .header(HEADER_USER_EMAIL, claims.getSubject())
                    .header(HEADER_USER_ROLES, roles.toString())
                    .build();
            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (JwtException | IllegalArgumentException e) {
            return unauthorized(exchange, "Invalid or expired token");
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String detail) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"title\":\"Invalid token\",\"status\":401,\"detail\":\"" + detail + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
