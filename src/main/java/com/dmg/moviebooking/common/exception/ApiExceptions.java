package com.dmg.moviebooking.common.exception;

/**
 * Application exceptions, grouped so the set of failure modes is easy to scan.
 * Each maps to an HTTP status in {@link GlobalExceptionHandler}.
 */
public final class ApiExceptions {

    private ApiExceptions() {
    }

    /** 404 — a referenced entity does not exist. */
    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) {
            super(message);
        }
    }

    /** 400 — the request is structurally valid but semantically wrong. */
    public static class BadRequestException extends RuntimeException {
        public BadRequestException(String message) {
            super(message);
        }
    }

    /** 403 — the caller is authenticated but not allowed to do this. */
    public static class ForbiddenException extends RuntimeException {
        public ForbiddenException(String message) {
            super(message);
        }
    }

    /** 409 — a conflict with current state (e.g. duplicate, illegal transition). */
    public static class ConflictException extends RuntimeException {
        public ConflictException(String message) {
            super(message);
        }
    }

    /**
     * 409 — one or more requested seats could not be held/booked because another
     * booking won the race or the seats are no longer available. This is the
     * concurrency-control signal surfaced to callers.
     */
    public static class SeatUnavailableException extends RuntimeException {
        public SeatUnavailableException(String message) {
            super(message);
        }
    }
}
