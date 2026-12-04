package org.ledanbio.shop.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtValidatorTest {

    private static final String SECRET = "gateway-test-secret-0123456789abcdef0123456789abcdef";

    private String token(long uid, List<String> roles) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .claims(Map.of("uid", uid, "roles", roles))
                .subject("user@test.dev")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();
    }

    @Test
    void parsesValidTokenAndExtractsClaims() {
        JwtValidator validator = new JwtValidator(SECRET);
        var claims = validator.parse(token(42L, List.of("ROLE_ADMIN")));
        assertEquals("user@test.dev", claims.getSubject());
        assertEquals(42L, validator.userId(claims));
        assertEquals(List.of("ROLE_ADMIN"), validator.roles(claims));
    }

    @Test
    void rejectsTamperedToken() {
        JwtValidator validator = new JwtValidator(SECRET);
        String good = token(1L, List.of("ROLE_USER"));
        String tampered = good.substring(0, good.length() - 4) + "XXXX";
        assertThrows(Exception.class, () -> validator.parse(tampered));
    }
}
