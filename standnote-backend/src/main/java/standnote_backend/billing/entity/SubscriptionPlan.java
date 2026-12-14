package standnote_backend.billing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import standnote_backend.billing.enums.SubscriptionPlanCode;

import java.time.Instant;

@Entity
@Table(name = "subscription_plans")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPlan {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, length = 30)
    private SubscriptionPlanCode code;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "tagline", nullable = false, length = 255)
    private String tagline;

    @Column(name = "currency", nullable = false, length = 10)
    private String currency;

    @Column(name = "regular_price_monthly_paise", nullable = false)
    private long regularPriceMonthlyPaise;

    @Column(name = "price_monthly_paise", nullable = false)
    private long priceMonthlyPaise;

    @Column(name = "price_yearly_paise", nullable = false)
    private long priceYearlyPaise;

    @Column(name = "offer_enabled", nullable = false)
    private boolean offerEnabled;

    @Column(name = "offer_label", length = 80)
    private String offerLabel;

    @Column(name = "offer_expires_at")
    private Instant offerExpiresAt;

    @Column(name = "max_upload_bytes", nullable = false)
    private long maxUploadBytes;

    @Column(name = "storage_limit_bytes", nullable = false)
    private long storageLimitBytes;

    @Column(name = "monthly_transcription_minutes", nullable = false)
    private int monthlyTranscriptionMinutes;

    @Column(name = "monthly_meeting_limit", nullable = false)
    private int monthlyMeetingLimit;

    @Column(name = "max_meeting_duration_minutes", nullable = false)
    private int maxMeetingDurationMinutes;

    @Column(name = "max_workspaces", nullable = false)
    private int maxWorkspaces;

    @Column(name = "max_members", nullable = false)
    private int maxMembers;

    @Column(name = "retention_days", nullable = false)
    private int retentionDays;

    @Column(name = "autopay_supported", nullable = false)
    private boolean autopaySupported;

    @Column(name = "priority_processing", nullable = false)
    private boolean priorityProcessing;

    @Column(name = "advanced_analytics", nullable = false)
    private boolean advancedAnalytics;

    @Column(name = "active", nullable = false)
    private boolean active;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
