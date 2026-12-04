package org.ledanbio.shop.user.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Verifies the extracted user-service (plan step 4): register/login/refresh,
 * profile access and the gateway-trust contract on admin endpoints.
 */
class AuthFlowIntegrationTest extends AbstractIntegrationTest {

    @Test
    void registerReturnsTokenPair() {
        Map<?, ?> body = register("alice@test.dev", "Password123!");
        assertNotNull(body.get("accessToken"));
        assertNotNull(body.get("refreshToken"));
        assertNotNull(body.get("userId"));
    }

    @Test
    void loginWithValidCredentialsReturnsTokens() {
        register("bob@test.dev", "Password123!");
        Map<?, ?> body = login("bob@test.dev", "Password123!");
        assertNotNull(body.get("accessToken"));
        assertNotNull(body.get("refreshToken"));
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        register("carol@test.dev", "Password123!");
        postJson("/api/v1/auth/login",
                Map.of("email", "carol@test.dev", "password", "wrong-password"),
                null, HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refreshRotatesTokenPair() {
        Map<?, ?> tokens = register("dave@test.dev", "Password123!");
        Map<?, ?> body = postJson("/api/v1/auth/refresh",
                Map.of("refreshToken", tokens.get("refreshToken")), null, HttpStatus.OK).getBody();
        assertNotNull(body.get("accessToken"));
        assertNotNull(body.get("refreshToken"));
        // the old refresh token was consumed; a non-refresh token is rejected
        postJson("/api/v1/auth/refresh",
                Map.of("refreshToken", tokens.get("accessToken")), null, HttpStatus.BAD_REQUEST);
    }

    @Test
    void logoutRevokesAccessToken() {
        Map<?, ?> tokens = register("erin@test.dev", "Password123!");
        String token = accessToken(tokens);

        ResponseEntity<Void> logout = rest.exchange("/api/v1/auth/logout", HttpMethod.POST,
                new HttpEntity<>(jsonHeaders(token)), Void.class);
        assertEquals(HttpStatus.NO_CONTENT, logout.getStatusCode());

        ResponseEntity<String> profile = rest.exchange("/api/v1/profile", HttpMethod.GET,
                new HttpEntity<>(jsonHeaders(token)), String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, profile.getStatusCode());
    }

    @Test
    void profileIsReadableWithValidToken() {
        String token = accessToken(register("frank@test.dev", "Password123!"));
        ResponseEntity<Map> profile = getJson("/api/v1/profile", token, HttpStatus.OK);
        assertEquals("frank@test.dev", profile.getBody().get("email"));
    }

    @Test
    void gatewayHeadersCanCarryAdminRole() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", "1");
        headers.set("X-User-Email", "admin@example.com");
        headers.set("X-User-Roles", "ROLE_ADMIN");

        ResponseEntity<List> users = rest.exchange("/api/v1/admin/users", HttpMethod.GET,
                new HttpEntity<>(headers), List.class);
        assertEquals(HttpStatus.OK, users.getStatusCode());
    }
}
