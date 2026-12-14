package standnote_backend.verification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.email.config.EmailProperties;
import standnote_backend.verification.entity.EmailVerificationChallenge;
import standnote_backend.verification.repository.EmailVerificationChallengeRepository;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VerificationAttemptService {

    private final EmailVerificationChallengeRepository challengeRepository;
    private final EmailProperties emailProperties;

    /**
     * Commits failed OTP attempts in a separate transaction so application exceptions
     * thrown by the caller do not roll back brute-force attempt tracking.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recordFailedAttempt(UUID challengeId) {
        EmailVerificationChallenge challenge = challengeRepository.findById(challengeId).orElse(null);
        if (challenge == null || !challenge.isActive()) {
            return 0;
        }
        int nextCount = challenge.getFailedAttemptCount() + 1;
        challenge.setFailedAttemptCount(nextCount);
        if (nextCount >= emailProperties.getVerification().getMaxAttempts()) {
            challenge.setRevokedAt(Instant.now());
        }
        challengeRepository.saveAndFlush(challenge);
        return nextCount;
    }
}
