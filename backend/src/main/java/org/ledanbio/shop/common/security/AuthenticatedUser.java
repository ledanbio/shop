package org.ledanbio.shop.common.security;

import java.io.Serializable;
import java.util.List;

/**
 * Lightweight principal used by the monolith after user-service extraction
 * (plan step 4). Identity comes either from the gateway's {@code X-User-*}
 * headers or from stateless JWT claims — never from a {@code UserRepository}
 * lookup, because the users table is now owned by user-service.
 */
public record AuthenticatedUser(Long id, String email, List<String> roles) implements Serializable {

    public boolean isAdmin() {
        return roles != null && roles.stream()
                .map(role -> role.replace("ROLE_", ""))
                .anyMatch("ADMIN"::equals);
    }
}
