package com.inncosa.rentals.shared.error;

/** The user is signed in but their role does not allow the operation. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
