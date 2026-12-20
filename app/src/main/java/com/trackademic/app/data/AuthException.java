package com.trackademic.app.data;

/** A sign-in or sign-up problem with a message that is safe to show the student. */
public class AuthException extends Exception {
    public AuthException(String message) {
        super(message);
    }
}
