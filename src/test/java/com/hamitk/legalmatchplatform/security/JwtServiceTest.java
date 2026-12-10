package com.hamitk.legalmatchplatform.security;

import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.UserRole;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET = "dGVzdC1vbmx5LWp3dC1zZWNyZXQta2V5LWZvci11bml0LXRlc3RzLTI1NmJpdA==";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 86_400_000L);
    }

    @Test
    void generateToken_ShouldCreateValidTokenForMatchingUser() {
        User client = User.builder()
                .id(1L)
                .email("vatandas@test.com")
                .role(UserRole.ROLE_CLIENT)
                .verified(true)
                .build();

        User otherUser = User.builder()
                .id(2L)
                .email("baska@test.com")
                .role(UserRole.ROLE_CLIENT)
                .verified(true)
                .build();

        String token = jwtService.generateToken(client);

        assertNotNull(token);
        assertEquals("vatandas@test.com", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, client));
        assertFalse(jwtService.isTokenValid(token, otherUser));
    }

    @Test
    void generateToken_ShouldEmbedRoleAndVerifiedClaims() {
        User unverifiedLawyer = User.builder()
                .id(3L)
                .email("avukat@test.com")
                .role(UserRole.ROLE_LAWYER)
                .verified(false)
                .build();

        String token = jwtService.generateToken(unverifiedLawyer);

        String roleClaim = jwtService.extractClaim(token, claims -> claims.get("role", String.class));
        Boolean verifiedClaim = jwtService.extractClaim(token, claims -> claims.get("verified", Boolean.class));

        assertEquals("ROLE_LAWYER", roleClaim);
        assertEquals(Boolean.FALSE, verifiedClaim);
    }

    @Test
    void extractUsername_ShouldRejectTamperedToken() {
        User user = User.builder()
                .id(1L)
                .email("vatandas@test.com")
                .role(UserRole.ROLE_CLIENT)
                .verified(true)
                .build();

        String token = jwtService.generateToken(user);
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

        assertThrows(JwtException.class, () -> jwtService.extractUsername(tampered));
    }

    @Test
    void isTokenValid_ShouldRejectExpiredToken() {
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", -5_000L);

        User user = User.builder()
                .id(1L)
                .email("expired@test.com")
                .role(UserRole.ROLE_CLIENT)
                .verified(true)
                .build();

        String expiredToken = jwtService.generateToken(user);

        assertThrows(ExpiredJwtException.class, () -> jwtService.isTokenValid(expiredToken, user));
    }
}
