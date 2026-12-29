package com.musta.product_catalog_api.service;

import com.musta.product_catalog_api.dto.LoginRequest;
import com.musta.product_catalog_api.dto.LoginResponse;
import com.musta.product_catalog_api.dto.RegisterRequest;
import com.musta.product_catalog_api.entity.User;
import com.musta.product_catalog_api.entity.UserRole;
import com.musta.product_catalog_api.exception.ConflictException;
import com.musta.product_catalog_api.exception.InvalidCredentialsException;
import com.musta.product_catalog_api.repository.UserRepository;
import com.musta.product_catalog_api.security.JwtTokenProvider;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private static final Logger logger = LoggerFactory.getLogger(AuthenticationService.class);

    private final UserRepository userRepository;
    private final JwtTokenProvider tokenProvider;

    public AuthenticationService(UserRepository userRepository, JwtTokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.tokenProvider = tokenProvider;
    }

    public void register(RegisterRequest request) {
        logger.info("Registering new user: {}", request.getUsername());

        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            logger.warn("Username already exists: {}", request.getUsername());
            throw new ConflictException("Username already exists");
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            logger.warn("Password confirmation mismatch for user: {}", request.getUsername());
            throw new IllegalArgumentException("Passwords do not match");
        }

        String hashedPassword = BCrypt.hashpw(request.getPassword(), BCrypt.gensalt(12));
        User user = new User(request.getUsername(), hashedPassword, UserRole.USER);

        userRepository.save(user);
        logger.info("User registered successfully: {}", request.getUsername());
    }

    public LoginResponse login(LoginRequest request) {
        logger.info("User login attempt: {}", request.getUsername());

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> {
                    logger.warn("User not found: {}", request.getUsername());
                    return new InvalidCredentialsException("Invalid credentials");
                });

        if (!user.getActive()) {
            logger.warn("User account is inactive: {}", request.getUsername());
            throw new InvalidCredentialsException("Invalid credentials");
        }

        if (!BCrypt.checkpw(request.getPassword(), user.getPasswordHash())) {
            logger.warn("Invalid password for user: {}", request.getUsername());
            throw new InvalidCredentialsException("Invalid credentials");
        }

        String token = tokenProvider.generateToken(user.getUsername(), user.getRole().toString());
        long expiresIn = tokenProvider.getExpirationTime();

        logger.info("User logged in successfully: {}", request.getUsername());
        return new LoginResponse(token, expiresIn, user.getUsername(), user.getRole().toString());
    }

    public LoginResponse refreshToken(String token) {
        logger.info("Refreshing token");

        if (!tokenProvider.validateToken(token)) {
            logger.warn("Invalid token provided for refresh");
            throw new InvalidCredentialsException("Invalid token");
        }

        String username = tokenProvider.getUsernameFromToken(token);
        // Read the user again, so a disabled account or a changed role takes effect
        User user = userRepository.findByUsername(username)
                .filter(User::getActive)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid token"));
        String role = user.getRole().toString();

        String newToken = tokenProvider.generateToken(username, role);
        long expiresIn = tokenProvider.getExpirationTime();

        logger.info("Token refreshed successfully for user: {}", username);
        return new LoginResponse(newToken, expiresIn, username, role);
    }
}
