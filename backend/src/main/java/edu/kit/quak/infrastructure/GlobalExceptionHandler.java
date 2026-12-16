package edu.kit.quak.infrastructure;

import edu.kit.quak.application.circuit.exceptions.QasmParseException;
import edu.kit.quak.application.common.exceptions.AccessDeniedException;
import edu.kit.quak.application.common.exceptions.ConcurrentUpdateException;
import edu.kit.quak.application.common.exceptions.ResourceNotFoundException;
import edu.kit.quak.application.imports.exceptions.ImportTooLargeException;
import edu.kit.quak.application.user.exceptions.UserNotFoundException;
import edu.kit.quak.core.circuit.exceptions.CircuitComponentNotFoundException;
import edu.kit.quak.core.common.exception.DomainRuleViolationException;
import edu.kit.quak.core.common.exception.RequestedIndexOutOfBounds;
import edu.kit.quak.core.imports.exceptions.ImportGoneException;
import edu.kit.quak.infrastructure.imports.exceptions.ImportRateLimitExceededException;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Global exception handler that translates domain exceptions to HTTP responses. Follows RFC-7807
 * Problem Details for HTTP APIs.
 *
 * <p>Spring MVC's own exceptions (unknown path, unsupported method or media type, missing or
 * mistyped parameters) are answered by {@link ResponseEntityExceptionHandler} with their matching
 * 4xx status.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    public static final String INTERNAL_SERVER_ERROR = "Internal Server Error";

    /**
     * Handles validation failures from @Valid annotations.
     * Mapped to 400 Bad Request.
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        @NonNull MethodArgumentNotValidException ex,
        @NonNull HttpHeaders headers,
        @NonNull HttpStatusCode status,
        @NonNull WebRequest request
    ) {
        String errors = ex
            .getBindingResult()
            .getFieldErrors()
            .stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .collect(Collectors.joining(", "));

        log.warn("Validation failed: {}", errors);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        problem.setTitle("Invalid Request Content");
        problem.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(problem);
    }

    /**
     * Handles authentication failures.
     * Mapped to 401 Unauthorized.
     */
    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        log.warn("User Authentication Error: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        problem.setTitle("Unauthorized");
        return problem;
    }

    /**
     * Handles authorization and ownership check failures.
     * Mapped to 403 Forbidden.
     */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        log.warn("Forbidden Access: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        problem.setTitle("Access Denied");
        return problem;
    }

    /**
     * Handles cases where a resource is missing.
     * Mapped to 404 Not Found.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        log.warn("Resource not found: type={}, id={}", ex.getResourceType(), ex.getResourceId());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Resource Not Found");
        problem.setProperty("resourceType", ex.getResourceType());
        problem.setProperty("resourceId", ex.getResourceId());
        return problem;
    }

    /**
     * Handles a record that another request changed in the meantime.
     * Mapped to 409 Conflict.
     */
    @ExceptionHandler(ConcurrentUpdateException.class)
    public ProblemDetail handleConcurrentUpdate(ConcurrentUpdateException ex) {
        log.warn("Concurrent update: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Concurrent Update");
        return problem;
    }

    /**
     * Handles an import that expired or was already opened.
     * Mapped to 410 Gone.
     */
    @ExceptionHandler(ImportGoneException.class)
    public ProblemDetail handleImportGone(ImportGoneException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.GONE, ex.getMessage());
        problem.setTitle("Import No Longer Available");
        return problem;
    }

    /**
     * Handles imports whose code exceeds the configured limit.
     * Mapped to 413 Content Too Large.
     */
    @ExceptionHandler(ImportTooLargeException.class)
    public ProblemDetail handleImportTooLarge(ImportTooLargeException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, ex.getMessage());
        problem.setTitle("Code Too Large");
        problem.setProperty("maxLength", ex.getMaxLength());
        return problem;
    }

    /**
     * Handles clients that create too many imports.
     * Mapped to 429 Too Many Requests with a Retry-After header.
     */
    @ExceptionHandler(ImportRateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleImportRateLimit(ImportRateLimitExceededException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        problem.setTitle("Too Many Requests");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfter().toSeconds()))
            .body(problem);
    }

    /**
     * Handles cases where a circuit component is missing.
     * Mapped to 404 Not Found.
     */
    @ExceptionHandler(CircuitComponentNotFoundException.class)
    public ProblemDetail handleCircuitComponentNotFound(CircuitComponentNotFoundException ex) {
        log.warn("Circuit component not found: type={}, id={}", ex.getComponentType(), ex.getComponentId());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Resource Not Found");
        problem.setProperty("componentType", ex.getComponentType());
        problem.setProperty("componentId", ex.getComponentId());
        return problem;
    }

    /**
     * Handles failures while translating OpenQASM source into a circuit (syntax errors,
     * unsupported gates/operands, non-constant indices). Mapped to 400 Bad Request.
     */
    @ExceptionHandler(QasmParseException.class)
    public ProblemDetail handleQasmParseError(QasmParseException ex) {
        log.warn("OpenQASM parsing failed: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid OpenQASM Code");
        return problem;
    }

    /**
     * Handles business rule violations from the domain core.
     * Mapped to 422 Unprocessable Content.
     */
    @ExceptionHandler(DomainRuleViolationException.class)
    public ProblemDetail handleDomainViolation(DomainRuleViolationException ex) {
        log.warn("Domain rule violated: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        problem.setTitle("Business Rule Violation");
        return problem;
    }

    /**
     * Handles requested index out of bounds from the domain core.
     * Mapped to 422 Unprocessable Content.
     */
    @ExceptionHandler(RequestedIndexOutOfBounds.class)
    public ProblemDetail handleRequestedIndexOutOfBounds(RequestedIndexOutOfBounds ex) {
        log.warn("Requested index out of bounds: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        problem.setTitle("Requested Index Out Of Bounds");
        return problem;
    }

    /**
     * Handles illegal system states. Shields internal details from the client.
     * Mapped to 500 Internal Error.
     */
    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleIllegalState(IllegalStateException ex) {
        log.error(ex.getMessage(), ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_SERVER_ERROR);
        problem.setTitle(INTERNAL_SERVER_ERROR);
        return problem;
    }

    /**
     * Handles a request body Jackson could not turn into the expected object: a missing {@code type}
     * discriminator on a polymorphic operation, a null list entry, malformed JSON.
     * Mapped to 400 with the parser's own reason, which names the offending field.
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
        @NonNull HttpMessageNotReadableException ex,
        @NonNull HttpHeaders headers,
        @NonNull HttpStatusCode status,
        @NonNull WebRequest request
    ) {
        log.warn("Rejected unreadable request body: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "The request body could not be read: " + rootCauseMessage(ex)
        );
        problem.setTitle("Bad Request");
        return ResponseEntity.badRequest().body(problem);
    }

    /** Innermost cause message, which is where Jackson puts the actual field-level reason. */
    private static String rootCauseMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null ? throwable.getClass().getSimpleName() : message.split("\n")[0];
    }

    /**
     * Final fallback for unexpected exceptions. Provides full stack trace in logs.
     * Mapped to 500 Internal Error.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneralError(Exception ex) {
        log.error("An unexpected error occurred", ex);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
        problem.setTitle(INTERNAL_SERVER_ERROR);
        return problem;
    }
}
