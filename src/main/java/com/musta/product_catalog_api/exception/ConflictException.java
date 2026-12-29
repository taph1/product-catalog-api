package com.musta.product_catalog_api.exception;

// The request clashes with existing data: answered with 409
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
