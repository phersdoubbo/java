package com.example.taskboard.web;

import com.example.taskboard.domain.DuplicateTaskTitleException;
import com.example.taskboard.domain.InvalidTaskException;
import com.example.taskboard.domain.TaskNotFoundException;
import com.example.taskboard.domain.UnauthorizedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * {@code @RestControllerAdvice} — global API error mapping (one place for status codes).
 * Uses RFC 7807 ProblemDetail (Spring 6+).
 *
 * <p>Together with {@code spring.mvc.problemdetails.enabled=true}, this makes every error
 * — ours or Spring MVC's — answer {@code application/problem+json}.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(TaskNotFoundException.class)
    public ProblemDetail notFound(TaskNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidTaskException.class)
    public ProblemDetail invalid(InvalidTaskException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DuplicateTaskTitleException.class)
    public ProblemDetail duplicateTitle(DuplicateTaskTitleException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    /** A missing, unknown or expired demo bearer token. */
    @ExceptionHandler(UnauthorizedException.class)
    public ProblemDetail unauthorized(UnauthorizedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .findFirst()
                .orElse("validation failed");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    /** Unreadable body (broken JSON, wrong shape) — the client sent something we cannot bind. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadableBody(HttpMessageNotReadableException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "request body is missing or malformed JSON for this endpoint");
    }

    /** {@code ?status=NOPE} — the value is fine syntactically, not a known enum constant. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail badParameter(MethodArgumentTypeMismatchException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "invalid value for parameter '" + ex.getName() + "': " + ex.getValue());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail dataIntegrity(DataIntegrityViolationException ex) {
        // The only unique constraint on the table is the title, so a violation here is a
        // conflict with existing state (409), not a malformed request (400).
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "data constraint violated (often a duplicate title)");
    }
}
