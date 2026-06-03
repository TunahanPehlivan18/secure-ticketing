package com.ticketing.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

public class Exceptions {

    @ResponseStatus(HttpStatus.NOT_FOUND)
    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String resource, Object id) {
            super(resource + " not found: " + id);
        }
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    public static class EmailAlreadyExistsException extends RuntimeException {
        public EmailAlreadyExistsException(String email) {
            super("Email already registered: " + email);
        }
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    public static class OversellException extends RuntimeException {
        public OversellException(int requested, int available) {
            super("Cannot reserve " + requested + " seats; only " + available + " available.");
        }
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    public static class EventNotPublishedException extends RuntimeException {
        public EventNotPublishedException() {
            super("Reservations can only be made on published events.");
        }
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    public static class InvalidReservationStateException extends RuntimeException {
        public InvalidReservationStateException(String message) { super(message); }
    }

    @ResponseStatus(HttpStatus.FORBIDDEN)
    public static class AccessDeniedException extends RuntimeException {
        public AccessDeniedException() {
            super("You do not have permission to perform this action.");
        }
    }

    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public static class InvalidCredentialsException extends RuntimeException {
        public InvalidCredentialsException() { super("Invalid email or password."); }
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public static class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String msg) { super(msg); }
    }
}
