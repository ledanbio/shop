package org.ledanbio.shop.media.integration;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Date;
import java.util.Map;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class MediaFlowIntegrationTest {

    private static final String JWT_SECRET =
            "integration-test-secret-key-0123456789abcdef0123456789abcdef";

    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> JWT_SECRET);
        registry.add("app.upload.local-path", () -> tempUploadDir.toString());
        registry.add("app.upload.allowed-types", () -> "image/jpeg,image/png,image/webp,image/gif");
        registry.add("app.upload.base-url", () -> "/uploads/products");
    }

    @Autowired
    private TestRestTemplate rest;

    @MockitoBean
    private JwtDecoder internalJwtDecoder;

    @org.junit.jupiter.api.BeforeEach
    void configureInternalJwtDecoder() {
        Instant now = Instant.now();
        given(internalJwtDecoder.decode(anyString())).willAnswer(invocation -> Jwt.withTokenValue(invocation.getArgument(0))
                .header("alg", "RS256")
                .issuer("https://shop.internal")
                .subject("integration-test")
                .audience(List.of("media-service"))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .build());
    }

    private String generateToken(Long userId, String email, String role) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(email)
                .claims(Map.of("userId", userId, "role", role))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(key)
                .compact();
    }

    @Test
    void testUploadAndRetrieveMedia() {
        // 1. Upload via internal endpoint
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        byte[] fakeImageBytes = new byte[]{1, 2, 3, 4, 5};
        ByteArrayResource fileResource = new ByteArrayResource(fakeImageBytes) {
            @Override
            public String getFilename() {
                return "test-product.png";
            }
        };
        body.add("file", fileResource);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.set("X-Internal-Token", "integration-test-token");

        ResponseEntity<Map> uploadResp = rest.postForEntity(
                "/internal/media/upload",
                new HttpEntity<>(body, headers),
                Map.class
        );

        assertEquals(HttpStatus.OK, uploadResp.getStatusCode());
        assertNotNull(uploadResp.getBody());
        String imageUrl = (String) uploadResp.getBody().get("imageUrl");
        assertNotNull(imageUrl);
        assertTrue(imageUrl.startsWith("/uploads/products/"));

        // 2. Retrieve static file via GET /uploads/products/...
        ResponseEntity<byte[]> getFileResp = rest.getForEntity(imageUrl, byte[].class);
        assertEquals(HttpStatus.OK, getFileResp.getStatusCode());
        assertEquals(5, getFileResp.getBody().length);
    }
}
