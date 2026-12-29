package com.musta.product_catalog_api.controller;

import com.musta.product_catalog_api.dto.ApiResponse;
import com.musta.product_catalog_api.dto.LoginRequest;
import com.musta.product_catalog_api.dto.LoginResponse;
import com.musta.product_catalog_api.dto.RegisterRequest;
import com.musta.product_catalog_api.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "User authentication operations")
public class AuthController {

    private final AuthenticationService authenticationService;

    public AuthController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @Operation(summary = "Register a new user")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Object>> register(@Valid @RequestBody RegisterRequest request) {
        authenticationService.register(request);
        return new ResponseEntity<>(
                new ApiResponse<>(
                        true,
                        "User registered successfully",
                        "SUCCESS",
                        null
                ),
                HttpStatus.CREATED
        );
    }

    @Operation(summary = "Login and get JWT token")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authenticationService.login(request);
        return new ResponseEntity<>(
                new ApiResponse<>(
                        true,
                        "Login successful",
                        "SUCCESS",
                        response
                ),
                HttpStatus.OK
        );
    }

    @Operation(summary = "Refresh JWT token")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refreshToken(
            @RequestHeader("Authorization") String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return new ResponseEntity<>(
                    new ApiResponse<>(
                            false,
                            "Invalid authorization header",
                            "BAD_REQUEST",
                            null
                    ),
                    HttpStatus.BAD_REQUEST
            );
        }

        String token = authHeader.substring(7);
        LoginResponse response = authenticationService.refreshToken(token);

        return new ResponseEntity<>(
                new ApiResponse<>(
                        true,
                        "Token refreshed successfully",
                        "SUCCESS",
                        response
                ),
                HttpStatus.OK
        );
    }
}
