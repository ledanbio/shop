package org.ledanbio.shop.media.config;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> badRequest(IllegalArgumentException ex, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Bad request", ex.getMessage(),
                request, URI.create("https://api.shop.local/errors/bad-request"), Map.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> uploadTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return response(HttpStatus.PAYLOAD_TOO_LARGE, "File too large", "Размер файла превышает допустимый лимит",
                request, URI.create("https://api.shop.local/errors/bad-request"), Map.of());
    }

    @ExceptionHandler({ExpiredJwtException.class, SignatureException.class})
    public ResponseEntity<ProblemDetail> jwt(Exception ex, HttpServletRequest request) {
        URI type = ex instanceof ExpiredJwtException
                ? URI.create("https://api.shop.local/errors/jwt-expired")
                : URI.create("https://api.shop.local/errors/jwt-invalid-signature");
        return response(HttpStatus.UNAUTHORIZED, "Invalid token", "JWT токен недействителен или истёк", request,
                type, Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> denied(AccessDeniedException ex, HttpServletRequest request) {
        return response(HttpStatus.FORBIDDEN, "Access denied", "Недостаточно прав", request,
                URI.create("https://api.shop.local/errors/forbidden"), Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> unhandled(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception at {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error", "Внутренняя ошибка сервера",
                request, URI.create("https://api.shop.local/errors/internal-error"), Map.of());
    }

    private ResponseEntity<ProblemDetail> response(
            HttpStatus status, String title, String detail,
            HttpServletRequest request, URI type, Map<String, Object> extra
    ) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        pd.setType(type);
        pd.setInstance(URI.create(request.getRequestURI()));
        pd.setProperty("timestamp", OffsetDateTime.now());
        extra.forEach(pd::setProperty);
        return ResponseEntity.status(status).body(pd);
    }
}
