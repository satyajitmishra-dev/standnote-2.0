package standnote_backend.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.entity.SubscriptionUsage;
import standnote_backend.billing.entity.UploadReservation;
import standnote_backend.billing.enums.SubscriptionPlanCode;
import standnote_backend.billing.enums.UploadMode;
import standnote_backend.billing.enums.UploadReservationStatus;
import standnote_backend.billing.exception.QuotaExceededException;
import standnote_backend.billing.repository.SubscriptionUsageRepository;
import standnote_backend.billing.repository.UploadReservationRepository;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.user.User;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.storage.repository.AudioAssetRepository;
import standnote_backend.storage.service.AudioStorageService;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageQuotaService {

    private static final Duration RESERVATION_TTL = Duration.ofHours(6);

    private final SubscriptionService subscriptionService;
    private final SubscriptionPlanService planService;
    private final SubscriptionUsageRepository usageRepository;
    private final UploadReservationRepository reservationRepository;
    private final AudioAssetRepository audioAssetRepository;
    private final AudioStorageService audioStorageService;
    private final BillingNotificationService billingNotificationService;

    /**
     * Atomically validates single-file limit and total storage quota using PESSIMISTIC_WRITE lock
     * on the billing account's usage record, then reserves requestedBytes.
     */
    @Transactional
    public UploadReservation reserveStorage(
            User billingUser,
            Organization organization,
            RecordingSession session,
            String objectKey,
            long requestedBytes,
            UploadMode uploadMode,
            String idempotencyKey
    ) {
        Optional<UploadReservation> existing = reservationRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(billingUser);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        subscriptionService.ensureUsageRecord(billingUser, sub);

        SubscriptionUsage usage = usageRepository.findByUserIdForUpdate(billingUser.getId())
                .orElseThrow(() -> new IllegalStateException("Usage record missing for user " + billingUser.getId()));

        if (requestedBytes > plan.getMaxUploadBytes()) {
            String recPlan = recommendNextPlanForFileSize(plan.getCode(), requestedBytes);
            throw new QuotaExceededException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "FILE_SIZE_LIMIT_EXCEEDED",
                    buildFileSizeMessage(plan, recPlan),
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "maxUploadBytes", plan.getMaxUploadBytes(),
                            "requestedUploadBytes", requestedBytes
                    ),
                    recPlan != null,
                    recPlan,
                    "/billing/plans"
            );
        }

        long available = Math.max(0L,
                plan.getStorageLimitBytes() - usage.getUsedStorageBytes() - usage.getReservedStorageBytes());
        if (usage.getUsedStorageBytes() + usage.getReservedStorageBytes() + requestedBytes > plan.getStorageLimitBytes()) {
            String recPlan = recommendNextPlanForStorage(plan.getCode(),
                    usage.getUsedStorageBytes() + usage.getReservedStorageBytes() + requestedBytes);
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "STORAGE_LIMIT_EXCEEDED",
                    "You don't have enough storage for this recording. Free up space or upgrade your plan.",
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "storageLimitBytes", plan.getStorageLimitBytes(),
                            "usedStorageBytes", usage.getUsedStorageBytes(),
                            "reservedStorageBytes", usage.getReservedStorageBytes(),
                            "availableStorageBytes", available,
                            "requestedUploadBytes", requestedBytes
                    ),
                    recPlan != null,
                    recPlan,
                    "/billing/plans"
            );
        }

        usage.setReservedStorageBytes(usage.getReservedStorageBytes() + requestedBytes);
        usageRepository.save(usage);

        UploadReservation reservation = UploadReservation.builder()
                .billingUser(billingUser)
                .organization(organization)
                .recordingSession(session)
                .idempotencyKey(idempotencyKey)
                .objectKey(objectKey)
                .uploadMode(uploadMode)
                .requestedBytes(requestedBytes)
                .status(UploadReservationStatus.RESERVED)
                .expiresAt(Instant.now().plus(RESERVATION_TTL))
                .build();

        return reservationRepository.save(reservation);
    }

    /**
     * Converts a storage reservation into confirmed used storage using actual verified R2 bytes.
     */
    @Transactional
    public void confirmReservation(UUID reservationId, long actualVerifiedBytes) {
        UploadReservation reservation = reservationRepository.findById(reservationId).orElse(null);
        if (reservation == null || reservation.getStatus() == UploadReservationStatus.CONFIRMED) {
            return;
        }

        UUID billingUserId = reservation.getBillingUser().getId();
        SubscriptionUsage usage = usageRepository.findByUserIdForUpdate(billingUserId).orElse(null);
        if (usage != null) {
            long newReserved = Math.max(0L, usage.getReservedStorageBytes() - reservation.getRequestedBytes());
            usage.setReservedStorageBytes(newReserved);
            usage.setUsedStorageBytes(usage.getUsedStorageBytes() + Math.max(0L, actualVerifiedBytes));
            usageRepository.save(usage);

            checkAndNotifyStorageThresholds(reservation.getBillingUser(), usage);
        }

        reservation.setConfirmedBytes(actualVerifiedBytes);
        reservation.setConfirmedAt(Instant.now());
        reservation.setStatus(UploadReservationStatus.CONFIRMED);
        reservationRepository.save(reservation);
    }

    @Transactional
    public void releaseReservation(UUID reservationId, UploadReservationStatus terminalStatus) {
        UploadReservation reservation = reservationRepository.findById(reservationId).orElse(null);
        if (reservation == null) {
            return;
        }
        if (reservation.getStatus() != UploadReservationStatus.RESERVED
                && reservation.getStatus() != UploadReservationStatus.UPLOADING) {
            return;
        }

        UUID billingUserId = reservation.getBillingUser().getId();
        SubscriptionUsage usage = usageRepository.findByUserIdForUpdate(billingUserId).orElse(null);
        if (usage != null) {
            usage.setReservedStorageBytes(Math.max(0L, usage.getReservedStorageBytes() - reservation.getRequestedBytes()));
            usageRepository.save(usage);
        }

        reservation.setStatus(terminalStatus);
        reservation.setReleasedAt(Instant.now());
        reservationRepository.save(reservation);
    }

    @Transactional
    public void releaseStorageOnDeletion(UUID billingUserId, long deletedBytes) {
        if (deletedBytes <= 0) {
            return;
        }
        usageRepository.findByUserIdForUpdate(billingUserId).ifPresent(usage -> {
            usage.setUsedStorageBytes(Math.max(0L, usage.getUsedStorageBytes() - deletedBytes));
            usageRepository.save(usage);
        });
    }

    @Transactional
    public void reconcileUsage(UUID billingUserId) {
        usageRepository.findByUserIdForUpdate(billingUserId).ifPresent(usage -> {
            long actualUsed = audioAssetRepository.sumActiveFileSizeByBillingUserId(billingUserId);
            usage.setUsedStorageBytes(Math.max(0L, actualUsed));
            usage.setLastReconciledAt(Instant.now());
            usageRepository.save(usage);
        });
    }

    /**
     * Periodically aborts expired incomplete multipart/single upload reservations in R2
     * before releasing their reserved storage quota.
     */
    @Scheduled(fixedDelay = 300000)
    @Transactional
    public void cleanupExpiredReservations() {
        List<UploadReservation> expired = reservationRepository.findByStatusInAndExpiresAtBefore(
                List.of(UploadReservationStatus.RESERVED, UploadReservationStatus.UPLOADING),
                Instant.now()
        );
        for (UploadReservation res : expired) {
            try {
                if (res.getProviderUploadId() != null && !res.getProviderUploadId().isBlank()) {
                    audioStorageService.abortMultipartUpload(res.getObjectKey(), res.getProviderUploadId());
                } else if (audioStorageService.doesObjectExist(res.getObjectKey())
                        && audioAssetRepository.findByObjectKey(res.getObjectKey()).isEmpty()) {
                    audioStorageService.removeObject(res.getObjectKey());
                }
                releaseReservation(res.getId(), UploadReservationStatus.EXPIRED);
                log.info("Cleaned up expired upload reservation id={}, objectKey={}", res.getId(), res.getObjectKey());
            } catch (Exception ex) {
                log.warn("Failed cleanup for expired upload reservation id={}: {}", res.getId(), ex.getMessage());
            }
        }
    }

    private void checkAndNotifyStorageThresholds(User billingUser, SubscriptionUsage usage) {
        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(billingUser);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        if (plan.getStorageLimitBytes() <= 0) return;

        int pct = (int) Math.round(((double) usage.getUsedStorageBytes() / plan.getStorageLimitBytes()) * 100.0);
        if (pct >= 90) {
            billingNotificationService.notifyStorageWarning(
                    billingUser, usage.getId(), usage.getPeriodStart(), 90, plan.getName());
        } else if (pct >= 80) {
            billingNotificationService.notifyStorageWarning(
                    billingUser, usage.getId(), usage.getPeriodStart(), 80, plan.getName());
        }
    }

    private String recommendNextPlanForFileSize(SubscriptionPlanCode current, long requestedBytes) {
        if (current == SubscriptionPlanCode.SPARK) {
            if (requestedBytes <= planService.getPlan(SubscriptionPlanCode.FLOW).getMaxUploadBytes()) {
                return "FLOW";
            }
            if (requestedBytes <= planService.getPlan(SubscriptionPlanCode.SUMMIT).getMaxUploadBytes()) {
                return "SUMMIT";
            }
            return null;
        }
        if (current == SubscriptionPlanCode.FLOW
                && requestedBytes <= planService.getPlan(SubscriptionPlanCode.SUMMIT).getMaxUploadBytes()) {
            return "SUMMIT";
        }
        return null;
    }

    private String recommendNextPlanForStorage(SubscriptionPlanCode current, long neededTotalBytes) {
        if (current == SubscriptionPlanCode.SPARK) {
            if (neededTotalBytes <= planService.getPlan(SubscriptionPlanCode.FLOW).getStorageLimitBytes()) {
                return "FLOW";
            }
            if (neededTotalBytes <= planService.getPlan(SubscriptionPlanCode.SUMMIT).getStorageLimitBytes()) {
                return "SUMMIT";
            }
            return "SUMMIT";
        }
        if (current == SubscriptionPlanCode.FLOW) {
            return "SUMMIT";
        }
        return null;
    }

    private String buildFileSizeMessage(SubscriptionPlan plan, String recommendedPlan) {
        long maxMb = Math.max(1L, plan.getMaxUploadBytes() / 1_000_000L);
        if ("FLOW".equals(recommendedPlan)) {
            return String.format("This file is larger than the %d MB limit on your %s plan. Upgrade to Flow to upload files up to 599 MB.",
                    maxMb, plan.getName());
        }
        if ("SUMMIT".equals(recommendedPlan)) {
            return String.format("This file exceeds the upload limit on your %s plan. Upgrade to Summit to upload files up to 5 GB.",
                    plan.getName());
        }
        return String.format("This file exceeds the maximum allowed upload size on your %s plan.", plan.getName());
    }
}
