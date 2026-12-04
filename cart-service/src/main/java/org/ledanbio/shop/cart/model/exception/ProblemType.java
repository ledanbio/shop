package org.ledanbio.shop.cart.model.exception;

import java.net.URI;

public enum ProblemType {

    VALIDATION_ERROR(URI.create("https://api.shop.local/errors/validation-error")),
    BAD_REQUEST(URI.create("https://api.shop.local/errors/bad-request")),
    NOT_FOUND(URI.create("https://api.shop.local/errors/not-found")),
    CONFLICT(URI.create("https://api.shop.local/errors/conflict")),
    UNAUTHORIZED(URI.create("https://api.shop.local/errors/unauthorized")),
    FORBIDDEN(URI.create("https://api.shop.local/errors/forbidden")),
    SERVICE_UNAVAILABLE(URI.create("https://api.shop.local/errors/service-unavailable")),
    JWT_EXPIRED(URI.create("https://api.shop.local/errors/jwt-expired")),
    JWT_INVALID_SIGNATURE(URI.create("https://api.shop.local/errors/jwt-invalid-signature")),
    INTERNAL_ERROR(URI.create("https://api.shop.local/errors/internal-error"));

    private final URI uri;

    ProblemType(URI uri) {
        this.uri = uri;
    }

    public URI getUri() {
        return uri;
    }
}
