package org.ledanbio.shop.review.model.exception;

import java.net.URI;

public enum ProblemType {
    VALIDATION_ERROR, RESOURCE_NOT_FOUND, UNAUTHORIZED, FORBIDDEN, BAD_REQUEST,
    CONFLICT, INTERNAL_ERROR;

    public URI getUri() {
        return URI.create("https://api.shop.local/errors/" + name().toLowerCase().replace('_', '-'));
    }
}