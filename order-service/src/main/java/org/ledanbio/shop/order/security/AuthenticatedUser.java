package org.ledanbio.shop.order.security;

import java.io.Serializable;
import java.util.List;

/**
 * Lightweight principal for order-service (plan step 7). Identity comes either
 * from the gateway's {@code X-User-*} headers or from stateless JWT claims —
 * never from a database lookup, because users are owned by user-service.
 */
public record AuthenticatedUser(Long id, String email, List<String> roles) implements Serializable {

    public boolean isAdmin() {
        return roles != null && roles.stream()
                .map(role -> role.replace("ROLE_", ""))
                .anyMatch("ADMIN"::equals);
    }
}