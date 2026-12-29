package com.musta.product_catalog_api;

import com.musta.product_catalog_api.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("JwtTokenProvider Tests")
class JwtTokenProviderTest {

    @Autowired
    private JwtTokenProvider tokenProvider;

    private String testToken;
    private static final String TEST_USERNAME = "testuser";
    private static final String TEST_ROLE = "USER";

    @BeforeEach
    void setUp() {
        testToken = tokenProvider.generateToken(TEST_USERNAME, TEST_ROLE);
    }

    @Test
    @DisplayName("Should generate valid JWT token")
    void testGenerateToken() {
        assertNotNull(testToken);
        assertTrue(testToken.length() > 0);
        assertTrue(tokenProvider.validateToken(testToken));
    }

    @Test
    @DisplayName("Should extract username from token")
    void testGetUsernameFromToken() {
        String username = tokenProvider.getUsernameFromToken(testToken);
        assertEquals(TEST_USERNAME, username);
    }

    @Test
    @DisplayName("Should extract role from token")
    void testGetRoleFromToken() {
        String role = tokenProvider.getRoleFromToken(testToken);
        assertEquals(TEST_ROLE, role);
    }

    @Test
    @DisplayName("Should validate valid token")
    void testValidateValidToken() {
        boolean isValid = tokenProvider.validateToken(testToken);
        assertTrue(isValid);
    }

    @Test
    @DisplayName("Should reject invalid token")
    void testValidateInvalidToken() {
        String invalidToken = "invalid.token.here";
        boolean isValid = tokenProvider.validateToken(invalidToken);
        assertFalse(isValid);
    }
}
