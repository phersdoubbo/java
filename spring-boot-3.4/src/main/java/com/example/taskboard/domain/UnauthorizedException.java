package com.example.taskboard.domain;

/** Unchecked: a missing, unknown or expired credential on the demo auth endpoints. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
