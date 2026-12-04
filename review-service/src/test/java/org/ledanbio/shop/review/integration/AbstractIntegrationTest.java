package org.ledanbio.shop.review.integration;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * Base class for review-service integration tests: real PostgreSQL (Testcontainers)
 * + a real Kafka broker so the outbox relay can round-trip review.events.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    protected static final String JWT_SECRET =
            "integration-test-secret-key-0123456789abcdef0123456789abcdef";

    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("shop_reviews_test")
                    .withUsername("shop")
                    .withPassword("shop");

    static final KafkaContainer KAFKA =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

    static {
        POSTGRES.start();
        KAFKA.start();
    }

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("jwt.secret", () -> JWT_SECRET);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        // Keep the outbox relay out of the hot loop of tests that inspect rows directly.
        registry.add("app.outbox.relay-enabled", () -> Boolean.FALSE);
        // Review-service depends on catalog/order internal APIs; mock them in the flow test.
        registry.add("app.catalog-service.url", () -> "http://localhost:59999");
        registry.add("app.order-service.url", () -> "http://localhost:59999");
    }

    @Autowired
    protected TestRestTemplate rest;

    protected String generateToken(Long userId, String email, String role) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(email)
                .claims(Map.of("uid", userId, "roles", java.util.List.of(role)))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(key)
                .compact();
    }

    protected HttpHeaders jsonHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    protected HttpHeaders gatewayUserHeaders(Long userId, String email) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-User-Id", String.valueOf(userId));
        headers.set("X-User-Email", email);
        headers.set("X-User-Roles", "ROLE_USER");
        return headers;
    }

    protected HttpHeaders gatewayAdminHeaders(Long userId, String email) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-User-Id", String.valueOf(userId));
        headers.set("X-User-Email", email);
        headers.set("X-User-Roles", "ROLE_ADMIN");
        return headers;
    }
}