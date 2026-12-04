package org.ledanbio.shop.user.integration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * End-to-end flows over user-service's real HTTP API using PostgreSQL and Redis
 * from Testcontainers (plan step 4 verification).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    private static final String JWT_SECRET =
            "integration-test-secret-key-0123456789abcdef0123456789abcdef";

    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("shop_users_test")
                    .withUsername("shop")
                    .withPassword("shop");

    static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("jwt.secret", () -> JWT_SECRET);
        registry.add("app.bootstrap-admin.email", () -> "admin@example.com");
        registry.add("app.bootstrap-admin.password", () -> "Admin123!");
    }

    @org.springframework.beans.factory.annotation.Autowired
    protected TestRestTemplate rest;

    protected HttpHeaders jsonHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    protected Map<?, ?> register(String email, String password) {
        ResponseEntity<Map> resp = rest.postForEntity("/api/v1/auth/register",
                new HttpEntity<>(Map.of(
                        "firstName", "Test",
                        "lastName", "User",
                        "email", email,
                        "password", password), jsonHeaders(null)), Map.class);
        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        return resp.getBody();
    }

    protected Map<?, ?> login(String email, String password) {
        ResponseEntity<Map> resp = rest.postForEntity("/api/v1/auth/login",
                new HttpEntity<>(Map.of("email", email, "password", password), jsonHeaders(null)), Map.class);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        return resp.getBody();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    protected ResponseEntity<Map> postJson(String path, Object body, String token, HttpStatus expected) {
        ResponseEntity<Map> resp = rest.exchange(path, HttpMethod.POST,
                new HttpEntity(body, jsonHeaders(token)), Map.class);
        assertEquals(expected, resp.getStatusCode());
        return resp;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    protected ResponseEntity<Map> getJson(String path, String token, HttpStatus expected) {
        ResponseEntity<Map> resp = rest.exchange(path, HttpMethod.GET,
                new HttpEntity(jsonHeaders(token)), Map.class);
        assertEquals(expected, resp.getStatusCode());
        return resp;
    }

    protected String accessToken(Map<?, ?> authBody) {
        assertNotNull(authBody);
        return (String) authBody.get("accessToken");
    }
}
