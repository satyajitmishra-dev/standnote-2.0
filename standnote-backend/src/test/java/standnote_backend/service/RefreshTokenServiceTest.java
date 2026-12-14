package standnote_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import standnote_backend.config.JwtProperties;
import standnote_backend.entity.auth.RefreshToken;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.RefreshTokenRepository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Spy
    private JwtProperties jwtProperties = new JwtProperties();

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("John Developer")
                .email("john@example.com")
                .passwordHash("hashed-password")
                .status(UserStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Should successfully create a refresh token and store only the SHA-256 hash")
    void shouldCreateRefreshToken() {
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        String rawToken = refreshTokenService.createRefreshToken(testUser);

        assertNotNull(rawToken);
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());

        RefreshToken savedToken = captor.getValue();
        assertEquals(testUser, savedToken.getUser());
        assertEquals(refreshTokenService.hashToken(rawToken), savedToken.getTokenHash());
        assertNotEquals(rawToken, savedToken.getTokenHash()); // Raw token is NOT stored
        assertTrue(savedToken.getExpiresAt().isAfter(OffsetDateTime.now()));
        assertNull(savedToken.getRevokedAt());
    }

    @Test
    @DisplayName("Should successfully rotate a valid refresh token")
    void shouldRotateRefreshToken() {
        String oldRawToken = "valid-old-raw-token";
        String oldHash = refreshTokenService.hashToken(oldRawToken);

        RefreshToken oldToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .tokenHash(oldHash)
                .expiresAt(OffsetDateTime.now().plusDays(5))
                .createdAt(OffsetDateTime.now().minusDays(2))
                .build();

        when(refreshTokenRepository.findByTokenHash(oldHash)).thenReturn(Optional.of(oldToken));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            if (t.getId() == null) {
                t.setId(UUID.randomUUID());
            }
            return t;
        });

        RefreshTokenService.TokenRotationResult result = refreshTokenService.rotateRefreshToken(oldRawToken);

        assertNotNull(result.rawRefreshToken());
        assertNotEquals(oldRawToken, result.rawRefreshToken());
        assertEquals(testUser, result.user());

        // Verify old token is marked revoked and linked to replacement
        assertNotNull(oldToken.getRevokedAt());
        assertNotNull(oldToken.getReplacedBy());
    }

    @Test
    @DisplayName("Should detect reuse of a revoked refresh token and invalidate user token family")
    void shouldDetectRevokedTokenReuse() {
        String reusedRawToken = "stolen-reused-token";
        String tokenHash = refreshTokenService.hashToken(reusedRawToken);

        RefreshToken revokedToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .tokenHash(tokenHash)
                .expiresAt(OffsetDateTime.now().plusDays(3))
                .revokedAt(OffsetDateTime.now().minusHours(1))
                .replacedBy(UUID.randomUUID())
                .build();

        when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(revokedToken));

        ApiException ex = assertThrows(ApiException.class, () ->
                refreshTokenService.rotateRefreshToken(reusedRawToken)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        // Verify entire family is revoked
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(testUser.getId()), any(OffsetDateTime.class));
    }

    @Test
    @DisplayName("Should reject an expired refresh token")
    void shouldRejectExpiredRefreshToken() {
        String expiredRawToken = "expired-token";
        String tokenHash = refreshTokenService.hashToken(expiredRawToken);

        RefreshToken expiredToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .tokenHash(tokenHash)
                .expiresAt(OffsetDateTime.now().minusMinutes(5)) // Expired
                .build();

        when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(expiredToken));

        ApiException ex = assertThrows(ApiException.class, () ->
                refreshTokenService.rotateRefreshToken(expiredRawToken)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertTrue(ex.getMessage().toLowerCase().contains("expired"));
    }

    @Test
    @DisplayName("Should successfully revoke token on logout")
    void shouldRevokeTokenOnLogout() {
        String rawToken = "token-to-logout";
        String tokenHash = refreshTokenService.hashToken(rawToken);

        RefreshToken activeToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .tokenHash(tokenHash)
                .expiresAt(OffsetDateTime.now().plusDays(7))
                .build();

        when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(activeToken));

        refreshTokenService.revokeRefreshToken(rawToken);

        assertNotNull(activeToken.getRevokedAt());
        verify(refreshTokenRepository).save(activeToken);
    }
}

