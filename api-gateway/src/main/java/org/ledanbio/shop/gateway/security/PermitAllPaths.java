package org.ledanbio.shop.gateway.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Paths that skip JWT validation, mirroring the monolith's public endpoints
 * (login/register/refresh, catalog reads, actuator, uploads, JWKS, preflight).
 */
@ConfigurationProperties(prefix = "app.gateway.permit-all")
public class PermitAllPaths {

    private List<String> paths = List.of();

    public List<String> getPaths() {
        return paths;
    }

    public void setPaths(List<String> paths) {
        this.paths = paths;
    }

    public boolean matches(String method, String path) {
        for (String pattern : paths) {
            if (matchesPattern(method, pattern, path)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesPattern(String method, String pattern, String path) {
        String[] parts = pattern.trim().split("\\s+");
        if (parts.length >= 2 && !parts[0].equalsIgnoreCase(method)) {
            return false;
        }
        String p = parts.length >= 2 ? parts[1] : parts[0];
        if (p.endsWith("/**")) {
            return path.startsWith(p.substring(0, p.length() - 3));
        }
        return path.equals(p);
    }
}
