package com.musta.product_catalog_api.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.musta.product_catalog_api.dto.ApiResponse;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.validation.FieldError;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404 - custom resource not found
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleResourceNotFound(ResourceNotFoundException ex) {
       logger.warn("Resource not found: {}", ex.getMessage());

       ApiResponse<Object> response = new ApiResponse<>(
               false,
               ex.getMessage(),
               "RESOURCE_NOT_FOUND",
               null
       );

       return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    // 400 - validation errors (optional improvement)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Object>> handleBadRequest(IllegalArgumentException ex) {
       logger.warn("Bad request: {}", ex.getMessage());

       ApiResponse<Object> response = new ApiResponse<>(
               false,
               ex.getMessage(),
               "BAD_REQUEST",
               null
       );

       return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // 400 - unreadable/missing request body
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
       logger.warn("Bad request - missing or unreadable body: {}", ex.getMessage());

       ApiResponse<Object> response = new ApiResponse<>(
               false,
               "Required request body is missing or unreadable",
               "BAD_REQUEST",
               null
       );

       return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // 401 - authentication required
    @ExceptionHandler(AuthenticationCredentialsNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleAuthenticationRequired(AuthenticationCredentialsNotFoundException ex) {
       logger.warn("Authentication required: {}", ex.getMessage());

       ApiResponse<Object> response = new ApiResponse<>(
               false,
               "Authentication is required to access this resource",
               "UNAUTHORIZED",
               null
       );

       return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
    }

    // 403 - access denied
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDenied(AccessDeniedException ex) {
       logger.warn("Access denied: {}", ex.getMessage());

       ApiResponse<Object> response = new ApiResponse<>(
               false,
               "Access denied",
               "FORBIDDEN",
               null
       );

       return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponse<Object>> handleInvalidCredentialsException(InvalidCredentialsException ex) {
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Object>> handleConflictException(ConflictException ex) {
        return error(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleDataIntegrityViolationException(DataIntegrityViolationException ex) {
        return error(HttpStatus.CONFLICT, "CONFLICT", "The change clashes with existing data");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Invalid value for '" + ex.getName() + "'");
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingRequestHeaderException(MissingRequestHeaderException ex) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Missing header: " + ex.getHeaderName());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNoResourceFoundException(NoResourceFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Page not found");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", ex.getMessage());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException ex) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", "Send the request as application/json");
    }

    private ResponseEntity<ApiResponse<Object>> error(HttpStatus status, String code, String message) {
        logger.warn("{}: {}", status, message);
        return new ResponseEntity<>(new ApiResponse<>(false, message, code, null), status);
    }

    // 500 - fallback error
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleGeneralException(Exception ex) {
       logger.error("Internal server error occurred", ex);

       ApiResponse<Object> response = new ApiResponse<>(
               false,
               "Internal server error",
               "INTERNAL_SERVER_ERROR",
               null
       );

       return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
       Map<String, String> errors = new HashMap<>();

       for (FieldError error : ex.getBindingResult().getFieldErrors()) {
           errors.put(error.getField(), error.getDefaultMessage());
       }

       logger.debug("Validation errors: {}", errors);

       ApiResponse<Object> response = new ApiResponse<>(
               false,
               "Validation failed",
               "VALIDATION_ERROR",
               errors
       );
       return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }
}