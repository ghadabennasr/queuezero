package com.queuezero.backend.web;

import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * One consistent error format for the whole API (see {@link ApiErrors}).
 * The parent class recognises Spring's own errors (bad JSON, wrong method, unknown address...).
 * Errors raised by the login checks never get here: {@link SecurityErrorHandler} answers those.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Object> handleStatus(ResponseStatusException ex) {
        int status = ex.getStatusCode().value();
        String message = ex.getReason() == null ? ApiErrors.messageFor(status) : ex.getReason();
        return ResponseEntity.status(ex.getStatusCode()).body(ApiErrors.body(ApiErrors.codeFor(status), message));
    }

    /** Anything unexpected: the details go to the log, never to the caller. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.internalServerError()
                .body(ApiErrors.body(ApiErrors.codeFor(500), ApiErrors.messageFor(500)));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(ApiErrors.body("VALIDATION_ERROR", message));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        int code = status.value();
        if (code >= 500) {
            log.error("Request failed", ex);
        }
        return ResponseEntity.status(status).headers(headers)
                .body(ApiErrors.body(ApiErrors.codeFor(code), ApiErrors.messageFor(code)));
    }
}
