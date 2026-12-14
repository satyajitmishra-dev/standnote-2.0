package standnote_backend.verification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.service.SubscriptionService;
import standnote_backend.email.config.EmailProperties;
import standnote_backend.email.entity.EmailOutbox;
import standnote_backend.email.enums.EmailType;
import standnote_backend.email.service.EmailOutboxService;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.UserRepository;
import standnote_backend.verification.dto.VerificationResultResponseDto;
import standnote_backend.verification.entity.EmailVerificationChallenge;
import standnote_backend.verification.repository.EmailVerificationChallengeRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final EmailVerificationChallengeRepository challengeRepository;
    private final UserRepository userRepository;
    private final EmailOutboxService outboxService;
    private final EmailProperties emailProperties;
    private final VerificationAttemptService attemptService;
    private final SubscriptionService subscriptionService;

    private final SecureRandom secureRandom = new SecureRandom();
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public record IssuedChallenge(UUID challengeId, String emailDeliveryStatus) {}

    @Transactional
    public IssuedChallenge issueChallengeAndQueueEmail(User user) {
        String normalizedEmail = user.getEmail().trim().toLowerCase();
        Instant now = Instant.now();

        // Invalidate any previous active challenge and cancel its pending outbox emails
        challengeRepository.findFirstByUserIdAndConsumedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(user.getId())
                .ifPresent(prev -> outboxService.cancelPendingEmailsForResource(prev.getId()));
        challengeRepository.revokeAllActiveByUserId(user.getId(), now);

        String otp = generateOtp(emailProperties.getVerification().getOtpLength());
        String rawToken = generateOpaqueToken();
        String tokenHash = sha256Hex(rawToken);
        String otpHash = hmacOtp(user.getId(), normalizedEmail, tokenHash, otp);

        Instant otpExpiresAt = now.plus(emailProperties.getVerification().getOtpExpirationMinutes(), ChronoUnit.MINUTES);
        Instant tokenExpiresAt = now.plus(emailProperties.getVerification().getLinkExpirationMinutes(), ChronoUnit.MINUTES);

        EmailVerificationChallenge challenge = EmailVerificationChallenge.builder()
                .user(user)
                .normalizedEmail(normalizedEmail)
                .tokenHash(tokenHash)
                .otpHash(otpHash)
                .otpExpiresAt(otpExpiresAt)
                .tokenExpiresAt(tokenExpiresAt)
                .failedAttemptCount(0)
                .build();

        challenge = challengeRepository.saveAndFlush(challenge);

        String payloadJson = serializePayload(user.getFullName(), otp, rawToken);
        EmailOutbox outbox = outboxService.enqueueEmail(
                EmailType.EMAIL_VERIFICATION,
                normalizedEmail,
                "EMAIL_VERIFICATION",
                challenge.getId(),
                payloadJson,
                "email-verif:" + challenge.getId()
        );

        return new IssuedChallenge(challenge.getId(), outbox.getDeliveryStatus().name());
    }

    @Transactional
    public VerificationResultResponseDto verifyOtp(UUID challengeId, String otp) {
        EmailVerificationChallenge challenge = challengeRepository.findByIdWithUserForUpdate(challengeId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OTP",
                        "Invalid or expired verification code."));

        User user = challenge.getUser();
        if (user.isEmailVerified()) {
            return successResponse();
        }
        if (!challenge.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_EXPIRED",
                    "This verification code is no longer active. Please request a new code.");
        }

        Instant now = Instant.now();
        if (challenge.getOtpExpiresAt().isBefore(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_EXPIRED",
                    "Your verification code has expired. Request a new code.");
        }

        int maxAttempts = emailProperties.getVerification().getMaxAttempts();
        if (challenge.getFailedAttemptCount() >= maxAttempts) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_ATTEMPTS_EXCEEDED",
                    "Too many incorrect attempts. Please request a new verification code.");
        }

        if (!user.getEmail().trim().equalsIgnoreCase(challenge.getNormalizedEmail())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OTP",
                    "Email address has changed. Please request a new verification code.");
        }

        String expectedHash = challenge.getOtpHash();
        String actualHash = hmacOtp(user.getId(), challenge.getNormalizedEmail(), challenge.getTokenHash(), otp.trim());
        boolean matches = MessageDigest.isEqual(
                expectedHash.getBytes(StandardCharsets.UTF_8),
                actualHash.getBytes(StandardCharsets.UTF_8)
        );

        if (!matches) {
            int attempts = attemptService.recordFailedAttempt(challenge.getId());
            if (attempts >= maxAttempts) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_ATTEMPTS_EXCEEDED",
                        "Too many incorrect attempts. Please request a new verification code.");
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OTP",
                    "The code you entered is incorrect. Please try again.");
        }

        consumeAndMarkVerified(challenge, user, now);
        return successResponse();
    }

    @Transactional
    public VerificationResultResponseDto verifyLink(String rawToken) {
        String tokenHash = sha256Hex(rawToken.trim());
        EmailVerificationChallenge challenge = challengeRepository.findByTokenHashWithUserForUpdate(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_TOKEN",
                        "This verification link is invalid or has already been used."));

        User user = challenge.getUser();
        if (user.isEmailVerified()) {
            return successResponse();
        }
        if (!challenge.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_TOKEN",
                    "This verification link is invalid or has already been used.");
        }
        if (challenge.getTokenExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VERIFICATION_TOKEN_EXPIRED",
                    "Your verification link has expired. Please request a new verification email.");
        }
        if (!user.getEmail().trim().equalsIgnoreCase(challenge.getNormalizedEmail())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_TOKEN",
                    "Email address has changed. Please request a new verification email.");
        }

        consumeAndMarkVerified(challenge, user, Instant.now());
        return successResponse();
    }

    @Transactional
    public void resendVerification(String rawEmail) {
        String normalizedEmail = rawEmail.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail).orElse(null);

        // Generic behavior for non-existent or already-verified accounts to prevent enumeration
        if (user == null || user.isEmailVerified()) {
            return;
        }
        if (user.getStatus() == UserStatus.SUSPENDED || user.getStatus() == UserStatus.DEACTIVATED) {
            return;
        }

        Instant now = Instant.now();
        var latestOpt = challengeRepository.findFirstByUserIdAndConsumedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(user.getId());
        if (latestOpt.isPresent()) {
            long elapsedSec = ChronoUnit.SECONDS.between(latestOpt.get().getCreatedAt(), now);
            int cooldown = emailProperties.getVerification().getResendCooldownSeconds();
            if (elapsedSec < cooldown) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "VERIFICATION_RATE_LIMITED",
                        "Please wait " + (cooldown - elapsedSec) + " seconds before requesting another verification email.");
            }
        }

        long resendsLastHour = challengeRepository.countByUserIdAndCreatedAtAfter(
                user.getId(), now.minus(1, ChronoUnit.HOURS));
        if (resendsLastHour >= emailProperties.getVerification().getMaxResendsPerHour()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "VERIFICATION_RATE_LIMITED",
                    "Maximum verification email limit reached. Please try again later.");
        }

        issueChallengeAndQueueEmail(user);
    }

    private void consumeAndMarkVerified(EmailVerificationChallenge challenge, User user, Instant now) {
        challenge.setConsumedAt(now);
        challengeRepository.saveAndFlush(challenge);
        outboxService.cancelPendingEmailsForResource(challenge.getId());

        user.setEmailVerified(true);
        user.setEmailVerifiedAt(OffsetDateTime.now());
        if (user.getStatus() == UserStatus.PENDING) {
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.saveAndFlush(user);
        subscriptionService.ensureSparkSubscription(user);

        try {
            String welcomeJson = objectMapper.writeValueAsString(Map.of(
                    "fullName", user.getFullName() != null ? user.getFullName() : "there"
            ));
            outboxService.enqueueEmail(
                    EmailType.WELCOME,
                    user.getEmail(),
                    EmailType.WELCOME.name(),
                    user.getId(),
                    welcomeJson,
                    "welcome_" + user.getId()
            );
        } catch (Exception ex) {
            log.warn("Failed to enqueue welcome email for userId={}: {}", user.getId(), ex.getMessage());
        }

        log.info("Email verified for userId={}", user.getId());
    }

    private VerificationResultResponseDto successResponse() {
        return VerificationResultResponseDto.builder()
                .success(true)
                .message("Your email has been verified successfully. You can now sign in.")
                .data(VerificationResultResponseDto.VerificationData.builder()
                        .emailVerified(true)
                        .loginRequired(true)
                        .build())
                .build();
    }

    private String generateOtp(int length) {
        int bound = (int) Math.pow(10, length);
        int code = secureRandom.nextInt(bound);
        return String.format("%0" + length + "d", code);
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String hmacOtp(UUID userId, String email, String tokenHash, String otp) {
        String secret = emailProperties.getVerification().getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("EMAIL_VERIFICATION_SECRET must be configured");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.trim().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String message = userId + ":" + email + ":" + tokenHash + ":EMAIL_VERIFICATION:" + otp;
            return HexFormat.of().formatHex(mac.doFinal(message.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash OTP", ex);
        }
    }

    private String serializePayload(String fullName, String otp, String rawToken) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "fullName", fullName != null ? fullName : "",
                    "otp", otp,
                    "rawToken", rawToken
            ));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize verification email payload", ex);
        }
    }
}
