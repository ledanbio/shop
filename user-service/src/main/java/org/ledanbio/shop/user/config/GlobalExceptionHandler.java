package org.ledanbio.shop.user.config;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * RFC 7807 problem responses for user-service (same contract as the monolith's
 * GlobalExceptionHandler, trimmed to the exceptions this service can throw).
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final URI VALIDATION_ERROR = URI.create("https://api.shop.com/problems/validation-error");
    private static final URI NOT_FOUND = URI.create("https://api.shop.com/problems/not-found");
    private static final URI UNAUTHORIZED = URI.create("https://api.shop.com/problems/unauthorized");
    private static final URI FORBIDDEN = URI.create("https://api.shop.com/problems/forbidden");
    private static final URI BAD_REQUEST = URI.create("https://api.shop.com/problems/bad-request");
    private static final URI INTERNAL_ERROR = URI.create("https://api.shop.com/problems/internal-error");
    private static final URI JWT_EXPIRED = URI.create("https://api.shop.com/problems/jwt-expired");
    private static final URI JWT_INVALID_SIGNATURE = URI.create("https://api.shop.com/problems/jwt-invalid-signature");

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field = error instanceof FieldError fieldError ? fieldError.getField() : error.getObjectName();
            errors.put(field, error.getDefaultMessage());
        });
        return response(HttpStatus.BAD_REQUEST, "Validation failed",
                "Один или несколько параметров имеют недопустимые значения", request,
                VALIDATION_ERROR, Map.of("errors", errors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> constraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> errors.put(v.getPropertyPath().toString(), v.getMessage()));
        return response(HttpStatus.BAD_REQUEST, "Constraint violation", "Параметры запроса не прошли проверку",
                request, VALIDATION_ERROR, Map.of("errors", errors));
    }

    @ExceptionHandler({IllegalArgumentException.class,
            HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ProblemDetail> badRequest(Exception ex, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Bad request", safeMessage(ex, "Некорректный запрос"),
                request, BAD_REQUEST, Map.of());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ProblemDetail> credentials(BadCredentialsException ex, HttpServletRequest request) {
        return response(HttpStatus.UNAUTHORIZED, "Invalid credentials", "Неверный email или пароль", request,
                UNAUTHORIZED, Map.of());
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ProblemDetail> unknownUser(UsernameNotFoundException ex, HttpServletRequest request) {
        // Do not leak whether the account exists
        return response(HttpStatus.UNAUTHORIZED, "Invalid credentials", "Неверный email или пароль", request,
                UNAUTHORIZED, Map.of());
    }

    @ExceptionHandler({ExpiredJwtException.class, SignatureException.class})
    public ResponseEntity<ProblemDetail> jwt(Exception ex, HttpServletRequest request) {
        URI type = ex instanceof ExpiredJwtException ? JWT_EXPIRED : JWT_INVALID_SIGNATURE;
        return response(HttpStatus.UNAUTHORIZED, "Invalid token", "JWT токен недействителен или истёк", request,
                type, Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> denied(AccessDeniedException ex, HttpServletRequest request) {
        return response(HttpStatus.FORBIDDEN, "Access denied", "Недостаточно прав", request,
                FORBIDDEN, Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> integrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, "Data conflict", "Операция нарушает ограничение базы данных",
                request, BAD_REQUEST, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> resource(NoResourceFoundException ex, HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "Resource not found", "Ресурс не найден", request,
                NOT_FOUND, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> unexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error",
                "Произошла внутренняя ошибка сервера", request, INTERNAL_ERROR, Map.of());
    }

    private ResponseEntity<ProblemDetail> response(HttpStatus status, String title, String detail,
                                                   HttpServletRequest request, URI type,
                                                   Map<String, ?> properties) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(type);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", OffsetDateTime.now());
        properties.forEach(problem::setProperty);
        return ResponseEntity.status(status).body(problem);
    }

    private String safeMessage(Exception ex, String fallback) {
        return ex.getMessage() == null || ex.getMessage().isBlank() ? fallback : ex.getMessage();
    }
}
