package com.musta.product_catalog_api;

import com.musta.product_catalog_api.dto.LoginRequest;
import com.musta.product_catalog_api.dto.LoginResponse;
import com.musta.product_catalog_api.dto.RegisterRequest;
import com.musta.product_catalog_api.entity.User;
import com.musta.product_catalog_api.entity.UserRole;
import com.musta.product_catalog_api.exception.ConflictException;
import com.musta.product_catalog_api.exception.InvalidCredentialsException;
import com.musta.product_catalog_api.repository.UserRepository;
import com.musta.product_catalog_api.security.JwtTokenProvider;
import com.musta.product_catalog_api.service.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mindrot.jbcrypt.BCrypt;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("AuthenticationService Tests")
class AuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthenticationService authenticationService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        registerRequest = new RegisterRequest("john", "Admin@123", "Admin@123");
        loginRequest = new LoginRequest("john", "Admin@123");
    }

    @Test
    @DisplayName("Should register user successfully with valid credentials")
    void testRegisterSuccess() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> authenticationService.register(registerRequest));

        verify(userRepository).findByUsername("john");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw exception when username already exists")
    void testRegisterDuplicateUsername() {
        User existingUser = new User("john", "hash", UserRole.USER);
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(existingUser));

        assertThrows(ConflictException.class, () -> authenticationService.register(registerRequest));
        verify(userRepository).findByUsername("john");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw exception when passwords don't match")
    void testRegisterPasswordMismatch() {
        RegisterRequest invalidRequest = new RegisterRequest("john", "Admin@123", "Admin@124");
        when(userRepository.findByUsername("john")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> authenticationService.register(invalidRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should login successfully with valid credentials")
    void testLoginSuccess() {
        String hashedPassword = BCrypt.hashpw("Admin@123", BCrypt.gensalt(12));
        User user = new User("john", hashedPassword, UserRole.USER);
        user.setId(1L);

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(tokenProvider.generateToken("john", "USER")).thenReturn("mock-token");
        when(tokenProvider.getExpirationTime()).thenReturn(86400L);

        LoginResponse response = authenticationService.login(loginRequest);

        assertNotNull(response);
        assertEquals("mock-token", response.getToken());
        assertEquals("john", response.getUsername());
        assertEquals("USER", response.getRole());

        verify(userRepository).findByUsername("john");
        verify(tokenProvider).generateToken("john", "USER");
    }

    @Test
    @DisplayName("Should throw exception for non-existent user")
    void testLoginUserNotFound() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authenticationService.login(loginRequest));
        verify(userRepository).findByUsername("john");
    }

    @Test
    @DisplayName("Should throw exception for invalid password")
    void testLoginInvalidPassword() {
        String hashedPassword = BCrypt.hashpw("CorrectPassword@123", BCrypt.gensalt(12));
        User user = new User("john", hashedPassword, UserRole.USER);

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class, () -> authenticationService.login(loginRequest));
        verify(userRepository).findByUsername("john");
        verify(tokenProvider, never()).generateToken(anyString(), anyString());
    }

    @Test
    @DisplayName("Should refresh token successfully")
    void testRefreshTokenSuccess() {
        String oldToken = "old-token";
        String newToken = "new-token";

        when(tokenProvider.validateToken(oldToken)).thenReturn(true);
        when(tokenProvider.getUsernameFromToken(oldToken)).thenReturn("john");
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(new User("john", "hash", UserRole.USER)));
        when(tokenProvider.generateToken("john", "USER")).thenReturn(newToken);
        when(tokenProvider.getExpirationTime()).thenReturn(86400L);

        LoginResponse response = authenticationService.refreshToken(oldToken);

        assertNotNull(response);
        assertEquals(newToken, response.getToken());
        verify(tokenProvider).validateToken(oldToken);
        verify(tokenProvider).generateToken("john", "USER");
    }

    @Test
    @DisplayName("Should not refresh the token of a disabled account")
    void testRefreshTokenInactiveUser() {
        User disabled = new User("john", "hash", UserRole.USER);
        disabled.setActive(false);
        when(tokenProvider.validateToken("token")).thenReturn(true);
        when(tokenProvider.getUsernameFromToken("token")).thenReturn("john");
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(disabled));

        assertThrows(InvalidCredentialsException.class, () -> authenticationService.refreshToken("token"));
    }
}
