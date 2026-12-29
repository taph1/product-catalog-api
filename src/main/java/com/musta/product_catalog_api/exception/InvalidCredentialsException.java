package com.musta.product_catalog_api.exception;

// Wrong username or password: answered with 401
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException(String message) {
        super(message);
    }
}
