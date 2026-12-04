package org.ledanbio.shop.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/** Publishes the public half of the internal RS256 service-token key. */
@RestController
public class WellKnownJwksController {

    private static final String KEY_ID = "shop-internal-v1";
    private final String publicKeyBase64;

    public WellKnownJwksController(
            @Value("${INTERNAL_JWT_PUBLIC_KEY_BASE64:}") String publicKeyBase64) {
        this.publicKeyBase64 = publicKeyBase64;
    }

    @GetMapping(path = "/.well-known/jwks.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> jwks() {
        if (publicKeyBase64.isBlank()) {
            throw new IllegalStateException("INTERNAL_JWT_PUBLIC_KEY_BASE64 is not configured");
        }
        try {
            byte[] encoded = Base64.getDecoder().decode(publicKeyBase64);
            RSAPublicKey key = (RSAPublicKey) KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(encoded));
            return Map.of("keys", List.of(Map.of(
                    "kty", "RSA",
                    "use", "sig",
                    "alg", "RS256",
                    "kid", KEY_ID,
                    "n", base64UrlUInt(key.getModulus()),
                    "e", base64UrlUInt(key.getPublicExponent())
            )));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load internal JWKS public key", e);
        }
    }

    private static String base64UrlUInt(BigInteger integer) {
        byte[] bytes = integer.toByteArray();
        if (bytes.length > 1 && bytes[0] == 0) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
