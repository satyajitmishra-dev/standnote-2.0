package standnote_backend.email.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.email.config.EmailProperties;
import standnote_backend.email.entity.EmailOutbox;
import standnote_backend.email.enums.EmailDeliveryStatus;
import standnote_backend.email.enums.EmailType;
import standnote_backend.email.repository.EmailOutboxRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailOutboxService {

    private static final Duration LEASE_DURATION = Duration.ofMinutes(2);

    private final EmailOutboxRepository outboxRepository;
    private final EmailPayloadCryptoService cryptoService;
    private final EmailProperties properties;

    @Transactional
    public EmailOutbox enqueueEmail(
            EmailType emailType,
            String recipientEmail,
            String templateType,
            UUID relatedResourceId,
            String rawJsonPayload,
            String idempotencyKey
    ) {
        Optional<EmailOutbox> existing = outboxRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        String encrypted = cryptoService.encrypt(rawJsonPayload);
        EmailOutbox outbox = EmailOutbox.builder()
                .emailType(emailType)
                .recipientEmail(recipientEmail)
                .templateType(templateType)
                .relatedResourceId(relatedResourceId)
                .encryptedPayload(encrypted)
                .idempotencyKey(idempotencyKey)
                .deliveryStatus(EmailDeliveryStatus.QUEUED)
                .attemptCount(0)
                .maxAttempts(properties.getDelivery().getMaxAttempts())
                .availableAt(Instant.now())
                .claimVersion(0L)
                .build();

        try {
            return outboxRepository.saveAndFlush(outbox);
        } catch (DataIntegrityViolationException ex) {
            return outboxRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> ex);
        }
    }

    @Transactional
    public void cancelPendingEmailsForResource(UUID relatedResourceId) {
        if (relatedResourceId == null) return;
        List<EmailOutbox> pending = outboxRepository.findByRelatedResourceIdAndDeliveryStatusIn(
                relatedResourceId,
                List.of(EmailDeliveryStatus.QUEUED, EmailDeliveryStatus.RETRY_SCHEDULED)
        );
        if (pending.isEmpty()) return;

        for (EmailOutbox item : pending) {
            item.setDeliveryStatus(EmailDeliveryStatus.CANCELLED);
            item.setEncryptedPayload(null);
            item.setLeaseOwner(null);
            item.setLeaseExpiresAt(null);
        }
        outboxRepository.saveAllAndFlush(pending);
    }

    @Transactional
    public List<EmailOutbox> claimClaimableEmails(int limit, String leaseOwner) {
        if (limit <= 0) return List.of();
        Instant now = Instant.now();
        List<EmailOutbox> candidates = outboxRepository.findAndLockClaimableEmails(now, limit);
        if (candidates.isEmpty()) return List.of();

        Instant leaseExpiry = now.plus(LEASE_DURATION);
        for (EmailOutbox item : candidates) {
            if (!item.getDeliveryStatus().canTransitionTo(EmailDeliveryStatus.SENDING)) {
                continue;
            }
            item.setDeliveryStatus(EmailDeliveryStatus.SENDING);
            item.setLeaseOwner(leaseOwner);
            item.setLeaseExpiresAt(leaseExpiry);
            item.setClaimVersion(item.getClaimVersion() + 1L);
            item.setAttemptCount(item.getAttemptCount() + 1);
        }
        return outboxRepository.saveAllAndFlush(candidates);
    }

    @Transactional
    public int recoverAbandonedEmails(int batchSize) {
        Instant now = Instant.now();
        List<EmailOutbox> expired = outboxRepository.findAndLockExpiredLeaseEmails(now, batchSize);
        if (expired.isEmpty()) return 0;

        int recovered = 0;
        for (EmailOutbox item : expired) {
            boolean canRetry = item.getAttemptCount() < item.getMaxAttempts();
            EmailDeliveryStatus next = canRetry
                    ? EmailDeliveryStatus.RETRY_SCHEDULED
                    : EmailDeliveryStatus.FAILED;
            if (!item.getDeliveryStatus().canTransitionTo(next)) continue;

            item.setDeliveryStatus(next);
            item.setClaimVersion(item.getClaimVersion() + 1L);
            item.setLeaseOwner(null);
            item.setLeaseExpiresAt(null);
            item.setLastErrorCode(canRetry ? "EMAIL_LEASE_EXPIRED" : "EMAIL_MAX_ATTEMPTS");
            item.setLastErrorMessage("Email delivery worker lease expired.");
            if (canRetry) {
                item.setAvailableAt(now.plus(computeBackoff(item.getAttemptCount(), null)));
            } else {
                item.setEncryptedPayload(null);
            }
            recovered++;
        }
        if (recovered > 0) {
            outboxRepository.saveAllAndFlush(expired);
        }
        return recovered;
    }

    @Transactional
    public void markAcceptedByProvider(
            UUID outboxId,
            String leaseOwner,
            long expectedClaimVersion,
            String providerEmailId
    ) {
        EmailOutbox item = outboxRepository.findById(outboxId).orElse(null);
        if (item == null || !isOwnedBy(item, leaseOwner, expectedClaimVersion)) return;

        item.setDeliveryStatus(EmailDeliveryStatus.ACCEPTED_BY_PROVIDER);
        item.setProviderEmailId(providerEmailId);
        item.setCompletedAt(Instant.now());
        item.setLeaseOwner(null);
        item.setLeaseExpiresAt(null);
        item.setEncryptedPayload(null); // Scrub sensitive OTP/token payload after provider acceptance
        item.setLastErrorCode(null);
        item.setLastErrorMessage(null);
        outboxRepository.saveAndFlush(item);
    }

    @Transactional
    public void markCancelled(UUID outboxId, String leaseOwner, long expectedClaimVersion, String reasonCode) {
        EmailOutbox item = outboxRepository.findById(outboxId).orElse(null);
        if (item == null || !isOwnedBy(item, leaseOwner, expectedClaimVersion)) return;

        item.setDeliveryStatus(EmailDeliveryStatus.CANCELLED);
        item.setLeaseOwner(null);
        item.setLeaseExpiresAt(null);
        item.setEncryptedPayload(null);
        item.setLastErrorCode(reasonCode);
        outboxRepository.saveAndFlush(item);
    }

    @Transactional
    public void markDeliveryFailure(
            UUID outboxId,
            String leaseOwner,
            long expectedClaimVersion,
            boolean retryable,
            String errorCode,
            String errorMessage,
            Duration retryAfter
    ) {
        EmailOutbox item = outboxRepository.findById(outboxId).orElse(null);
        if (item == null || !isOwnedBy(item, leaseOwner, expectedClaimVersion)) return;

        boolean canRetry = retryable && item.getAttemptCount() < item.getMaxAttempts();
        EmailDeliveryStatus next = canRetry
                ? EmailDeliveryStatus.RETRY_SCHEDULED
                : EmailDeliveryStatus.FAILED;

        item.setDeliveryStatus(next);
        item.setLeaseOwner(null);
        item.setLeaseExpiresAt(null);
        item.setLastErrorCode(truncate(errorCode, 80));
        item.setLastErrorMessage(truncate(errorMessage, 500));

        if (canRetry) {
            item.setAvailableAt(Instant.now().plus(computeBackoff(item.getAttemptCount(), retryAfter)));
        } else {
            item.setEncryptedPayload(null); // Scrub sensitive payload on terminal failure
        }
        outboxRepository.saveAndFlush(item);
    }

    private Duration computeBackoff(int attemptCount, Duration retryAfter) {
        long initialMs = Math.max(1000L, properties.getDelivery().getRetryInitialDelay().toMillis());
        long maxMs = Math.max(initialMs, properties.getDelivery().getRetryMaxDelay().toMillis());

        if (retryAfter != null) {
            return Duration.ofMillis(Math.min(maxMs, Math.max(1000L, retryAfter.toMillis())));
        }
        int exp = Math.max(0, Math.min(attemptCount - 1, 10));
        long baseMs = Math.min(maxMs, initialMs * (1L << exp));
        double jitter = 1.0 + ThreadLocalRandom.current().nextDouble(0.0, 0.25);
        return Duration.ofMillis(Math.min(maxMs, (long) (baseMs * jitter)));
    }

    private boolean isOwnedBy(EmailOutbox item, String leaseOwner, long expectedClaimVersion) {
        return item.getDeliveryStatus() == EmailDeliveryStatus.SENDING
                && item.getClaimVersion() == expectedClaimVersion
                && leaseOwner != null
                && leaseOwner.equals(item.getLeaseOwner());
    }

    private static String truncate(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }
}
