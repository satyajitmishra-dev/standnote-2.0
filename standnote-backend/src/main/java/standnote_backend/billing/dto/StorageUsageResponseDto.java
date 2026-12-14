package standnote_backend.billing.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class StorageUsageResponseDto {

    private String plan;
    private String planName;
    private StorageMetrics storage;
    private TranscriptionMetrics transcription;
    private MeetingMetrics meetings;
    private WorkspaceMetrics workspaces;
    private SubscriptionSummary subscription;
    private boolean overQuota;
    private String warningLevel; // NONE, WARNING_80, STRONG_90, BLOCKED_100
    private String warningMessage;

    @Getter
    @Builder
    public static class StorageMetrics {
        private long limitBytes;
        private long usedBytes;
        private long reservedBytes;
        private long availableBytes;
        private int usagePercentage;
        private long maxUploadBytes;
        private int retentionDays;
    }

    @Getter
    @Builder
    public static class TranscriptionMetrics {
        private int monthlyLimitMinutes;
        private long usedSeconds;
        private long reservedSeconds;
        private int usedMinutes;
        private int remainingMinutes;
    }

    @Getter
    @Builder
    public static class MeetingMetrics {
        private int monthlyLimit;
        private int used;
        private int remaining;
        private int maxDurationMinutes;
    }

    @Getter
    @Builder
    public static class WorkspaceMetrics {
        private int maxWorkspaces;
        private long ownedWorkspaces;
        private int maxMembersPerWorkspace;
    }

    @Getter
    @Builder
    public static class SubscriptionSummary {
        private String id;
        private String status;
        private String billingCycle;
        private String currency;
        private long agreedAmountPaise;
        private long regularAmountPaise;
        private boolean promotional;
        private boolean autopayEnabled;
        private boolean cancelAtPeriodEnd;
        private Instant currentPeriodStart;
        private Instant currentPeriodEnd;
        private Instant nextBillingAt;
    }
}
