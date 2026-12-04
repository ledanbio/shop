package org.ledanbio.shop.common.problemdetails;

import java.net.URI;

public final class ProblemType {

    private ProblemType() {}

    public static final URI VALIDATION_ERROR =
            URI.create("https://api.shop.com/problems/validation-error");

    public static final URI NOT_FOUND =
            URI.create("https://api.shop.com/problems/not-found");

    public static final URI UNAUTHORIZED =
            URI.create("https://api.shop.com/problems/unauthorized");

    public static final URI FORBIDDEN =
            URI.create("https://api.shop.com/problems/forbidden");

    public static final URI BAD_REQUEST =
            URI.create("https://api.shop.com/problems/bad-request");

    public static final URI INTERNAL_ERROR =
            URI.create("https://api.shop.com/problems/internal-error");

    public static final URI JWT_EXPIRED =
            URI.create("https://api.shop.com/problems/jwt-expired");

    public static final URI JWT_INVALID_SIGNATURE =
            URI.create("https://api.shop.com/problems/jwt-invalid-signature");
}
