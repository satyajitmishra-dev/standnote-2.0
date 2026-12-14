package standnote_backend.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.entity.SubscriptionUsage;
import standnote_backend.billing.enums.SubscriptionPlanCode;
import standnote_backend.billing.exception.QuotaExceededException;
import standnote_backend.billing.repository.SubscriptionUsageRepository;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.invitation.enums.InvitationStatus;
import standnote_backend.invitation.repository.OrganizationInvitationRepository;
import standnote_backend.repository.OrganizationMemberRepository;
import standnote_backend.repository.UserRepository;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuotaEnforcementService {

    private final SubscriptionService subscriptionService;
    private final SubscriptionPlanService planService;
    private final SubscriptionUsageRepository usageRepository;
    private final OrganizationMemberRepository memberRepository;
    private final OrganizationInvitationRepository invitationRepository;
    private final UserRepository userRepository;

    @Transactional
    public void enforceWorkspaceCreationAllowed(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User not found"));
        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(user);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());

        long owned = memberRepository.countByUserIdAndRole(userId, OrganizationRole.OWNER);
        if (owned >= plan.getMaxWorkspaces()) {
            String rec = nextPlan(plan.getCode());
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "WORKSPACE_LIMIT_EXCEEDED",
                    String.format("Your %s plan supports up to %d workspace(s). Upgrade to create additional workspaces.",
                            plan.getName(), plan.getMaxWorkspaces()),
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "maxWorkspaces", plan.getMaxWorkspaces(),
                            "ownedWorkspaces", owned
                    ),
                    rec != null,
                    rec,
                    "/billing/plans"
            );
        }
    }

    @Transactional
    public void enforceMemberCapacityAllowed(UUID organizationId, boolean countPendingInvites) {
        User billingUser = subscriptionService.resolveBillingUserForOrganization(organizationId);
        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(billingUser);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());

        long members = memberRepository.countByOrganizationId(organizationId);
        long pending = countPendingInvites
                ? invitationRepository.countByOrganizationIdAndStatus(organizationId, InvitationStatus.PENDING)
                : 0L;

        if (members + pending >= plan.getMaxMembers()) {
            String rec = nextPlan(plan.getCode());
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "MEMBER_LIMIT_EXCEEDED",
                    String.format("This workspace has reached the %d-member limit on the %s plan.",
                            plan.getMaxMembers(), plan.getName()),
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "maxMembers", plan.getMaxMembers(),
                            "currentMembers", members,
                            "pendingInvitations", pending
                    ),
                    rec != null,
                    rec,
                    "/billing/plans"
            );
        }
    }

    @Transactional
    public void enforceMeetingCreationAllowed(UUID organizationId) {
        User billingUser = subscriptionService.resolveBillingUserForOrganization(organizationId);
        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(billingUser);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        SubscriptionUsage usage = subscriptionService.ensureUsageRecord(billingUser, sub);

        if (usage.getMeetingsProcessedCount() >= plan.getMonthlyMeetingLimit()) {
            String rec = nextPlan(plan.getCode());
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "MEETING_LIMIT_EXCEEDED",
                    "You've reached your monthly meeting limit. Upgrade your plan to process more meetings.",
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "monthlyMeetingLimit", plan.getMonthlyMeetingLimit(),
                            "meetingsUsed", usage.getMeetingsProcessedCount()
                    ),
                    rec != null,
                    rec,
                    "/billing/plans"
            );
        }
    }

    @Transactional
    public void enforceRecordingStartAllowed(UUID organizationId) {
        enforceMeetingCreationAllowed(organizationId);
        User billingUser = subscriptionService.resolveBillingUserForOrganization(organizationId);
        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(billingUser);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        SubscriptionUsage usage = subscriptionService.ensureUsageRecord(billingUser, sub);

        if (usage.getUsedStorageBytes() >= plan.getStorageLimitBytes()) {
            String rec = nextPlan(plan.getCode());
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "STORAGE_LIMIT_EXCEEDED",
                    "Your storage is full. Delete recordings you no longer need or upgrade your plan.",
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "storageLimitBytes", plan.getStorageLimitBytes(),
                            "usedStorageBytes", usage.getUsedStorageBytes()
                    ),
                    rec != null,
                    rec,
                    "/billing/plans"
            );
        }

        long limitSeconds = plan.getMonthlyTranscriptionMinutes() * 60L;
        if (usage.getUsedTranscriptionSeconds() + usage.getReservedTranscriptionSeconds() >= limitSeconds) {
            String rec = nextPlan(plan.getCode());
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "TRANSCRIPTION_LIMIT_EXCEEDED",
                    "You've used all your transcription minutes for this month. Upgrade your plan or wait until your next usage period.",
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "monthlyTranscriptionMinutes", plan.getMonthlyTranscriptionMinutes(),
                            "usedSeconds", usage.getUsedTranscriptionSeconds()
                    ),
                    rec != null,
                    rec,
                    "/billing/plans"
            );
        }
    }

    @Transactional
    public void reserveTranscriptionAllowance(UUID organizationId, long estimatedSeconds) {
        User billingUser = subscriptionService.resolveBillingUserForOrganization(organizationId);
        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(billingUser);
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        subscriptionService.ensureUsageRecord(billingUser, sub);

        SubscriptionUsage usage = usageRepository.findByUserIdForUpdate(billingUser.getId())
                .orElseThrow(() -> new IllegalStateException("Usage record missing"));

        long maxDurationSeconds = plan.getMaxMeetingDurationMinutes() * 60L;
        if (estimatedSeconds > maxDurationSeconds) {
            String rec = nextPlan(plan.getCode());
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "MEETING_DURATION_LIMIT_EXCEEDED",
                    String.format("This recording exceeds the %d-minute maximum meeting duration on the %s plan.",
                            plan.getMaxMeetingDurationMinutes(), plan.getName()),
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "maxMeetingDurationMinutes", plan.getMaxMeetingDurationMinutes()
                    ),
                    rec != null,
                    rec,
                    "/billing/plans"
            );
        }

        long monthlyLimitSeconds = plan.getMonthlyTranscriptionMinutes() * 60L;
        long reserve = Math.max(1L, estimatedSeconds);
        if (usage.getUsedTranscriptionSeconds() + usage.getReservedTranscriptionSeconds() + reserve > monthlyLimitSeconds) {
            String rec = nextPlan(plan.getCode());
            throw new QuotaExceededException(
                    HttpStatus.CONFLICT,
                    "TRANSCRIPTION_LIMIT_EXCEEDED",
                    "You've used all your transcription minutes for this month. Upgrade your plan or wait until your next usage period.",
                    Map.of(
                            "currentPlan", plan.getCode().name(),
                            "monthlyTranscriptionMinutes", plan.getMonthlyTranscriptionMinutes(),
                            "usedSeconds", usage.getUsedTranscriptionSeconds(),
                            "reservedSeconds", usage.getReservedTranscriptionSeconds()
                    ),
                    rec != null,
                    rec,
                    "/billing/plans"
            );
        }

        usage.setReservedTranscriptionSeconds(usage.getReservedTranscriptionSeconds() + reserve);
        usageRepository.save(usage);
    }

    @Transactional
    public void confirmTranscriptionUsage(UUID organizationId, long reservedSeconds, long actualSeconds, boolean incrementMeetingCount) {
        User billingUser = subscriptionService.resolveBillingUserForOrganization(organizationId);
        usageRepository.findByUserIdForUpdate(billingUser.getId()).ifPresent(usage -> {
            usage.setReservedTranscriptionSeconds(
                    Math.max(0L, usage.getReservedTranscriptionSeconds() - Math.max(0L, reservedSeconds)));
            usage.setUsedTranscriptionSeconds(
                    usage.getUsedTranscriptionSeconds() + Math.max(0L, actualSeconds));
            if (incrementMeetingCount) {
                usage.setMeetingsProcessedCount(usage.getMeetingsProcessedCount() + 1);
            }
            usageRepository.save(usage);
        });
    }

    @Transactional
    public void releaseTranscriptionReservation(UUID organizationId, long reservedSeconds) {
        User billingUser = subscriptionService.resolveBillingUserForOrganization(organizationId);
        usageRepository.findByUserIdForUpdate(billingUser.getId()).ifPresent(usage -> {
            usage.setReservedTranscriptionSeconds(
                    Math.max(0L, usage.getReservedTranscriptionSeconds() - Math.max(0L, reservedSeconds)));
            usageRepository.save(usage);
        });
    }

    private String nextPlan(SubscriptionPlanCode code) {
        return switch (code) {
            case SPARK -> "FLOW";
            case FLOW -> "SUMMIT";
            case SUMMIT -> null;
        };
    }
}
