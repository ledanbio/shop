package org.ledanbio.shop.review.security;

import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Component
public class InternalServiceTokenProvider {
    private static final String KEY_ID = "shop-internal-v1";
    private final String privateKeyBase64;
    private final String serviceName;

    public InternalServiceTokenProvider(
            @Value("${INTERNAL_JWT_PRIVATE_KEY_BASE64:}") String privateKeyBase64,
            @Value("${spring.application.name}") String serviceName) {
        this.privateKeyBase64 = privateKeyBase64;
        this.serviceName = serviceName;
    }

    public String issue(String audience) {
        try {
            if (privateKeyBase64.isBlank()) {
                throw new IllegalStateException("INTERNAL_JWT_PRIVATE_KEY_BASE64 is not configured");
            }
            PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.getDecoder().decode(privateKeyBase64)));
            Instant now = Instant.now();
            return Jwts.builder()
                    .header().add("kid", KEY_ID).and()
                    .issuer("https://shop.internal")
                    .subject(serviceName)
                    .claim("aud", audience)
                    .id(UUID.randomUUID().toString())
                    .issuedAt(Date.from(now))
                    .expiration(Date.from(now.plusSeconds(60)))
                    .signWith(privateKey, Jwts.SIG.RS256)
                    .compact();
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot issue internal service token", exception);
        }
    }
}
