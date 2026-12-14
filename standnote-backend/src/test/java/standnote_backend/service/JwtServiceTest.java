package standnote_backend.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import standnote_backend.config.JwtProperties;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private JwtProperties jwtProperties;
    private User testUser;
    private SecretKey secretKey;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties();
        jwtProperties.setSecret("my-super-secret-key-that-is-at-least-256-bits-long-for-test-012345");
        jwtProperties.setIssuer("standnote-test");
        jwtProperties.setAccessTokenExpiration(60000); // 1 minute

        byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");

        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
        JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build();

        jwtService = new JwtService(encoder, decoder, jwtProperties);

        testUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Jane Doe")
                .email("jane.doe@example.com")
                .passwordHash("hashed-password")
                .status(UserStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Should successfully generate and validate a signed JWT token")
    void shouldGenerateAndValidateToken() {
        String token = jwtService.generateAccessToken(testUser);

        assertNotNull(token);
        assertTrue(jwtService.validateToken(token));
        assertEquals(testUser.getId(), jwtService.extractUserId(token));
    }

    @Test
    @DisplayName("Should reject an expired JWT token")
    void shouldRejectExpiredToken() {
        java.time.Instant pastIssuedAt = java.time.Instant.now().minusSeconds(3600);
        java.time.Instant pastExpiresAt = pastIssuedAt.plusSeconds(1800); // 30 mins after issue, but 30 mins in past

        org.springframework.security.oauth2.jose.jws.MacAlgorithm alg = org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256;
        org.springframework.security.oauth2.jwt.JwsHeader headers = org.springframework.security.oauth2.jwt.JwsHeader.with(alg).build();
        org.springframework.security.oauth2.jwt.JwtClaimsSet claims = org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
                .issuer(jwtProperties.getIssuer())
                .subject(testUser.getId().toString())
                .issuedAt(pastIssuedAt)
                .expiresAt(pastExpiresAt)
                .build();

        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
        String expiredToken = encoder.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(headers, claims)).getTokenValue();

        assertFalse(jwtService.validateToken(expiredToken));
    }

    @Test
    @DisplayName("Should reject a JWT with an invalid/tampered signature")
    void shouldRejectTamperedToken() {
        String token = jwtService.generateAccessToken(testUser);
        // Tamper with the token string
        String tamperedToken = token.substring(0, token.length() - 5) + "ABCDE";

        assertFalse(jwtService.validateToken(tamperedToken));
    }

    @Test
    @DisplayName("Should reject a token signed with a different key")
    void shouldRejectTokenSignedWithDifferentKey() {
        SecretKey differentKey = new SecretKeySpec("another-very-secret-key-that-is-256-bits-long-56789".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder differentEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(differentKey));

        JwtService foreignJwtService = new JwtService(differentEncoder, NimbusJwtDecoder.withSecretKey(differentKey).build(), jwtProperties);
        String foreignToken = foreignJwtService.generateAccessToken(testUser);

        // Validating foreign token with original jwtService should fail
        assertFalse(jwtService.validateToken(foreignToken));
    }
}
