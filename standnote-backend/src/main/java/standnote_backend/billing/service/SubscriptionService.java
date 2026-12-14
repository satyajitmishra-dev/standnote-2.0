package standnote_backend.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.dto.StorageUsageResponseDto;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.entity.SubscriptionUsage;
import standnote_backend.billing.enums.BillingCycle;
import standnote_backend.billing.enums.SubscriptionPlanCode;
import standnote_backend.billing.enums.SubscriptionStatus;
import standnote_backend.billing.repository.SubscriptionRepository;
import standnote_backend.billing.repository.SubscriptionUsageRepository;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.OrganizationMemberRepository;
import standnote_backend.repository.OrganizationRepository;
import standnote_backend.storage.repository.AudioAssetRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionUsageRepository usageRepository;
    private final SubscriptionPlanService planService;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final AudioAssetRepository audioAssetRepository;

    /**
     * Idempotently assigns the free SPARK subscription and usage tracker to a user.
     */
    @Transactional
    public Subscription ensureSparkSubscription(User user) {
        return subscriptionRepository.findCurrentByUserId(user.getId()).orElseGet(() -> {
            Instant now = Instant.now();
            Instant periodEnd = now.plus(30, ChronoUnit.DAYS);
            Subscription spark = Subscription.builder()
                    .user(user)
                    .planCode(SubscriptionPlanCode.SPARK)
                    .status(SubscriptionStatus.FREE)
                    .billingCycle(BillingCycle.MONTHLY)
                    .agreedAmountPaise(0L)
                    .regularAmountPaise(0L)
                    .currency("INR")
                    .promotional(false)
                    .provider("NONE")
                    .autopayEnabled(false)
                    .currentPeriodStart(now)
                    .currentPeriodEnd(periodEnd)
                    .build();
            try {
                spark = subscriptionRepository.saveAndFlush(spark);
                ensureUsageRecord(user, spark);
                log.info("Assigned default SPARK subscription to userId={}", user.getId());
                return spark;
            } catch (DataIntegrityViolationException ex) {
                return subscriptionRepository.findCurrentByUserId(user.getId()).orElseThrow(() -> ex);
            }
        });
    }

    @Transactional
    public SubscriptionUsage ensureUsageRecord(User user, Subscription subscription) {
        return usageRepository.findByUserId(user.getId()).orElseGet(() -> {
            long actualUsedBytes = audioAssetRepository.sumActiveFileSizeByBillingUserId(user.getId());
            SubscriptionUsage usage = SubscriptionUsage.builder()
                    .user(user)
                    .subscriptionId(subscription.getId())
                    .periodStart(subscription.getCurrentPeriodStart())
                    .periodEnd(subscription.getCurrentPeriodEnd())
                    .usedStorageBytes(Math.max(0L, actualUsedBytes))
                    .reservedStorageBytes(0L)
                    .usedTranscriptionSeconds(0L)
                    .reservedTranscriptionSeconds(0L)
                    .meetingsProcessedCount(0)
                    .lastReconciledAt(Instant.now())
                    .build();
            try {
                return usageRepository.saveAndFlush(usage);
            } catch (DataIntegrityViolationException ex) {
                return usageRepository.findByUserId(user.getId()).orElseThrow(() -> ex);
            }
        });
    }

    @Transactional
    public User resolveBillingUserForOrganization(UUID organizationId) {
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found"));
        if (org.getBillingUser() != null) {
            return org.getBillingUser();
        }
        User owner = memberRepository
                .findFirstByOrganizationIdAndRoleOrderByCreatedAtAsc(organizationId, OrganizationRole.OWNER)
                .map(m -> m.getUser())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization billing owner not found"));
        org.setBillingUser(owner);
        organizationRepository.save(org);
        return owner;
    }

    /**
     * Returns the current subscription for a user, automatically rotating expired monthly
     * free periods or falling back expired cancelled paid subscriptions to SPARK.
     */
    @Transactional
    public Subscription getOrRefreshCurrentSubscription(User user) {
        Subscription sub = ensureSparkSubscription(user);
        SubscriptionUsage usage = ensureUsageRecord(user, sub);

        Instant now = Instant.now();
        if (sub.getCurrentPeriodEnd().isBefore(now)) {
            if (sub.getStatus() == SubscriptionStatus.FREE) {
                // Reset monthly allowance for free SPARK user without resetting storage
                Instant newStart = now;
                Instant newEnd = now.plus(30, ChronoUnit.DAYS);
                sub.setCurrentPeriodStart(newStart);
                sub.setCurrentPeriodEnd(newEnd);
                subscriptionRepository.save(sub);

                usage.setPeriodStart(newStart);
                usage.setPeriodEnd(newEnd);
                usage.setUsedTranscriptionSeconds(0L);
                usage.setReservedTranscriptionSeconds(0L);
                usage.setMeetingsProcessedCount(0);
                usageRepository.save(usage);
            } else if (sub.getStatus() == SubscriptionStatus.CANCEL_AT_PERIOD_END
                    || sub.getStatus() == SubscriptionStatus.PAST_DUE) {
                // Paid period expired without renewal: fall back to SPARK while preserving data
                sub.setStatus(sub.getStatus() == SubscriptionStatus.CANCEL_AT_PERIOD_END
                        ? SubscriptionStatus.CANCELLED
                        : SubscriptionStatus.EXPIRED);
                sub.setEndedAt(now);
                sub.setAutopayEnabled(false);
                subscriptionRepository.saveAndFlush(sub);

                sub = ensureSparkSubscription(user);
                usage.setSubscriptionId(sub.getId());
                usage.setPeriodStart(sub.getCurrentPeriodStart());
                usage.setPeriodEnd(sub.getCurrentPeriodEnd());
                usage.setUsedTranscriptionSeconds(0L);
                usage.setReservedTranscriptionSeconds(0L);
                usage.setMeetingsProcessedCount(0);
                usageRepository.save(usage);
            }
        }
        return sub;
    }

    @Transactional
    public StorageUsageResponseDto getStorageAndUsageResponse(User user) {
        Subscription sub = getOrRefreshCurrentSubscription(user);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        SubscriptionUsage usage = ensureUsageRecord(user, sub);

        long limitBytes = plan.getStorageLimitBytes();
        long usedBytes = usage.getUsedStorageBytes();
        long reservedBytes = usage.getReservedStorageBytes();
        long availableBytes = Math.max(0L, limitBytes - usedBytes - reservedBytes);
        int usagePct = limitBytes > 0
                ? (int) Math.min(100, Math.round(((double) (usedBytes + reservedBytes) / limitBytes) * 100.0))
                : 0;
        boolean overQuota = usedBytes > limitBytes;

        String warningLevel = "NONE";
        String warningMessage = null;
        if (overQuota || usedBytes + reservedBytes >= limitBytes) {
            warningLevel = "BLOCKED_100";
            warningMessage = overQuota
                    ? String.format("Your current storage usage exceeds your %s plan allowance. Existing recordings remain available, but new uploads are paused.", plan.getName())
                    : "Your storage is full. Free up recordings or upgrade your plan to upload more.";
        } else if (usagePct >= 90) {
            warningLevel = "STRONG_90";
            warningMessage = "Your storage is over 90% full. Consider freeing space or upgrading your plan.";
        } else if (usagePct >= 80) {
            warningLevel = "WARNING_80";
            warningMessage = "You have used over 80% of your cloud storage.";
        }

        int usedMinutes = (int) Math.ceil(usage.getUsedTranscriptionSeconds() / 60.0);
        int remainingMinutes = Math.max(0, plan.getMonthlyTranscriptionMinutes() - usedMinutes);
        int remainingMeetings = Math.max(0, plan.getMonthlyMeetingLimit() - usage.getMeetingsProcessedCount());
        long ownedWorkspaces = memberRepository.countByUserIdAndRole(user.getId(), OrganizationRole.OWNER);

        return StorageUsageResponseDto.builder()
                .plan(plan.getCode().name())
                .planName(plan.getName())
                .overQuota(overQuota)
                .warningLevel(warningLevel)
                .warningMessage(warningMessage)
                .storage(StorageUsageResponseDto.StorageMetrics.builder()
                        .limitBytes(limitBytes)
                        .usedBytes(usedBytes)
                        .reservedBytes(reservedBytes)
                        .availableBytes(availableBytes)
                        .usagePercentage(usagePct)
                        .maxUploadBytes(plan.getMaxUploadBytes())
                        .retentionDays(plan.getRetentionDays())
                        .build())
                .transcription(StorageUsageResponseDto.TranscriptionMetrics.builder()
                        .monthlyLimitMinutes(plan.getMonthlyTranscriptionMinutes())
                        .usedSeconds(usage.getUsedTranscriptionSeconds())
                        .reservedSeconds(usage.getReservedTranscriptionSeconds())
                        .usedMinutes(usedMinutes)
                        .remainingMinutes(remainingMinutes)
                        .build())
                .meetings(StorageUsageResponseDto.MeetingMetrics.builder()
                        .monthlyLimit(plan.getMonthlyMeetingLimit())
                        .used(usage.getMeetingsProcessedCount())
                        .remaining(remainingMeetings)
                        .maxDurationMinutes(plan.getMaxMeetingDurationMinutes())
                        .build())
                .workspaces(StorageUsageResponseDto.WorkspaceMetrics.builder()
                        .maxWorkspaces(plan.getMaxWorkspaces())
                        .ownedWorkspaces(ownedWorkspaces)
                        .maxMembersPerWorkspace(plan.getMaxMembers())
                        .build())
                .subscription(StorageUsageResponseDto.SubscriptionSummary.builder()
                        .id(sub.getId().toString())
                        .status(sub.getStatus().name())
                        .billingCycle(sub.getBillingCycle().name())
                        .currency(sub.getCurrency())
                        .agreedAmountPaise(sub.getAgreedAmountPaise())
                        .regularAmountPaise(sub.getRegularAmountPaise())
                        .promotional(sub.isPromotional())
                        .autopayEnabled(sub.isAutopayEnabled())
                        .cancelAtPeriodEnd(sub.isCancelAtPeriodEnd())
                        .currentPeriodStart(sub.getCurrentPeriodStart())
                        .currentPeriodEnd(sub.getCurrentPeriodEnd())
                        .nextBillingAt(sub.getNextBillingAt())
                        .build())
                .build();
    }
}
