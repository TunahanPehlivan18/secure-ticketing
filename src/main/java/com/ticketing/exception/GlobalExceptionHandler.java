package com.ticketing.exception;

import com.ticketing.dto.response.Responses.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exceptions.ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNotFound(Exceptions.ResourceNotFoundException ex) {
        return ErrorResponse.of("NOT_FOUND", ex.getMessage(), 404);
    }

    @ExceptionHandler(Exceptions.EmailAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleEmailConflict(Exceptions.EmailAlreadyExistsException ex) {
        return ErrorResponse.of("CONFLICT", ex.getMessage(), 409);
    }

    @ExceptionHandler(Exceptions.OversellException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleOversell(Exceptions.OversellException ex) {
        return ErrorResponse.of("OVERSELL", ex.getMessage(), 409);
    }

    @ExceptionHandler(Exceptions.EventNotPublishedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleNotPublished(Exceptions.EventNotPublishedException ex) {
        return ErrorResponse.of("EVENT_NOT_PUBLISHED", ex.getMessage(), 409);
    }

    @ExceptionHandler(Exceptions.InvalidReservationStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleInvalidState(Exceptions.InvalidReservationStateException ex) {
        return ErrorResponse.of("INVALID_STATE", ex.getMessage(), 409);
    }

    @ExceptionHandler(Exceptions.InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleInvalidCredentials(Exceptions.InvalidCredentialsException ex) {
        return ErrorResponse.of("UNAUTHORIZED", ex.getMessage(), 401);
    }

    @ExceptionHandler(Exceptions.InvalidTokenException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleInvalidToken(Exceptions.InvalidTokenException ex) {
        return ErrorResponse.of("INVALID_TOKEN", ex.getMessage(), 400);
    }

    @ExceptionHandler({Exceptions.AccessDeniedException.class,
            org.springframework.security.access.AccessDeniedException.class})
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleForbidden(RuntimeException ex) {
        return ErrorResponse.of("FORBIDDEN", ex.getMessage(), 403);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleOptimisticLock(OptimisticLockingFailureException ex) {
        log.warn("Optimistic lock conflict: {}", ex.getMessage());
        return ErrorResponse.of("CONFLICT", "Resource was modified concurrently. Please retry.", 409);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return ErrorResponse.of("VALIDATION_ERROR", details, 400);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleGeneral(Exception ex) {
        log.error("Unhandled exception", ex);
        return ErrorResponse.of("INTERNAL_ERROR", "An unexpected error occurred.", 500);
    }
}
