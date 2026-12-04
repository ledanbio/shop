package org.ledanbio.shop.cart.config;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.cart.model.exception.BadRequestException;
import org.ledanbio.shop.cart.model.exception.CatalogUnavailableException;
import org.ledanbio.shop.cart.model.exception.InsufficientStockException;
import org.ledanbio.shop.cart.model.exception.ProblemType;
import org.ledanbio.shop.cart.model.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field = error instanceof FieldError fieldError ? fieldError.getField() : error.getObjectName();
            errors.put(field, error.getDefaultMessage());
        });
        return response(HttpStatus.BAD_REQUEST, "Validation failed",
                "Один или несколько параметров имеют недопустимые значения", request,
                ProblemType.VALIDATION_ERROR.getUri(), Map.of("errors", errors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> constraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> errors.put(v.getPropertyPath().toString(), v.getMessage()));
        return response(HttpStatus.BAD_REQUEST, "Constraint violation", "Параметры запроса не прошли проверку",
                request, ProblemType.VALIDATION_ERROR.getUri(), Map.of("errors", errors));
    }

    @ExceptionHandler({BadRequestException.class, IllegalArgumentException.class,
            HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ProblemDetail> badRequest(Exception ex, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Bad request", safeMessage(ex, "Некорректный запрос"),
                request, ProblemType.BAD_REQUEST.getUri(), Map.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProblemDetail> notFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage(), request,
                ProblemType.NOT_FOUND.getUri(), Map.of());
    }

    @ExceptionHandler(CatalogUnavailableException.class)
    public ResponseEntity<ProblemDetail> catalogUnavailable(CatalogUnavailableException ex, HttpServletRequest request) {
        log.warn("Catalog lookup failed while handling {} {}", request.getMethod(), request.getRequestURI(), ex);
        return response(HttpStatus.SERVICE_UNAVAILABLE, "Catalog unavailable",
                "Каталог временно недоступен. Повторите попытку позже", request,
                ProblemType.SERVICE_UNAVAILABLE.getUri(), Map.of());
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ProblemDetail> insufficientStock(InsufficientStockException ex, HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, "Insufficient stock", ex.getMessage(), request,
                ProblemType.CONFLICT.getUri(), Map.of());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ProblemDetail> credentials(BadCredentialsException ex, HttpServletRequest request) {
        return response(HttpStatus.UNAUTHORIZED, "Invalid credentials", "Неверный email или пароль", request,
                ProblemType.UNAUTHORIZED.getUri(), Map.of());
    }

    @ExceptionHandler({ExpiredJwtException.class, SignatureException.class})
    public ResponseEntity<ProblemDetail> jwt(Exception ex, HttpServletRequest request) {
        URI type = ex instanceof ExpiredJwtException
                ? ProblemType.JWT_EXPIRED.getUri()
                : ProblemType.JWT_INVALID_SIGNATURE.getUri();
        return response(HttpStatus.UNAUTHORIZED, "Invalid token", "JWT токен недействителен или истёк", request,
                type, Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> denied(AccessDeniedException ex, HttpServletRequest request) {
        return response(HttpStatus.FORBIDDEN, "Access denied", "Недостаточно прав", request,
                ProblemType.FORBIDDEN.getUri(), Map.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> uploadTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return response(HttpStatus.PAYLOAD_TOO_LARGE, "File too large", "Размер файла превышает допустимый лимит",
                request, ProblemType.BAD_REQUEST.getUri(), Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> conflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Конфликт данных: {}", ex.getMessage());
        return response(HttpStatus.CONFLICT, "Conflict", "Операция нарушает уникальность данных",
                request, ProblemType.CONFLICT.getUri(), Map.of());
    }

    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<ProblemDetail> invalidDataAccess(InvalidDataAccessApiUsageException ex, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Invalid query parameters",
                "Недопустимые параметры сортировки или фильтрации", request,
                ProblemType.BAD_REQUEST.getUri(), Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> resource(NoResourceFoundException ex, HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "Resource not found", "Ресурс не найден", request,
                ProblemType.NOT_FOUND.getUri(), Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> unexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error",
                "Произошла внутренняя ошибка сервера", request, ProblemType.INTERNAL_ERROR.getUri(), Map.of());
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
