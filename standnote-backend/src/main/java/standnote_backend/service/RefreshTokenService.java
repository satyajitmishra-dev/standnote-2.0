package standnote_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.config.JwtProperties;
import standnote_backend.entity.auth.RefreshToken;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.RefreshTokenRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties jwtProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Represents a generated raw token paired with the persisted entity.
     */
    public record TokenRotationResult(String rawRefreshToken, User user) {}

    /**
     * Creates and persists a hashed refresh token for the given user.
     * Returns the raw unhashed token to deliver to the client.
     */
    @Transactional
    public String createRefreshToken(User user) {
        String rawToken = generateRawToken();
        String tokenHash = hashToken(rawToken);

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime expiresAt = now.plusNanos(jwtProperties.getRefreshTokenExpiration() * 1_000_000);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(expiresAt)
                .createdAt(now)
                .build();

        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    /**
     * Rotates an existing refresh token with reuse detection and family revocation.
     */
    @Transactional
    public TokenRotationResult rotateRefreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Refresh token cannot be blank");
        }

        String tokenHash = hashToken(rawRefreshToken.trim());
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        User user = storedToken.getUser();

        // Security check: Reuse of an already-revoked refresh token indicates theft!
        if (storedToken.isRevoked()) {
            log.warn("Security Alert: Reuse of revoked refresh token detected for user: {}. Invalidating token family.", user.getId());
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), OffsetDateTime.now());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or revoked refresh token");
        }

        if (storedToken.isExpired()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has expired");
        }

        if (!user.isEmailVerified()) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), OffsetDateTime.now());
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before signing in.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), OffsetDateTime.now());
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_ACTIVE", "Account is not active");
        }

        // Generate and persist new rotated token
        String newRawToken = generateRawToken();
        String newTokenHash = hashToken(newRawToken);

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime newExpiresAt = now.plusNanos(jwtProperties.getRefreshTokenExpiration() * 1_000_000);

        RefreshToken newRefreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(newTokenHash)
                .expiresAt(newExpiresAt)
                .createdAt(now)
                .build();

        RefreshToken savedNewToken = refreshTokenRepository.save(newRefreshToken);

        // Revoke the old token and link to replacement
        storedToken.setRevokedAt(now);
        storedToken.setReplacedBy(savedNewToken.getId());
        refreshTokenRepository.save(storedToken);

        return new TokenRotationResult(newRawToken, user);
    }

    /**
     * Revokes a refresh token during user logout.
     */
    @Transactional
    public void revokeRefreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(rawRefreshToken.trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevokedAt(OffsetDateTime.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    /**
     * Computes a SHA-256 hash of the raw token for secure database storage.
     */
    public String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Generates a cryptographically strong 48-byte URL-safe base64 token (64 characters).
     */
    private String generateRawToken() {
        byte[] randomBytes = new byte[48];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}

