package standnote_backend.billing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import standnote_backend.entity.user.User;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscription_usage")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_usage_user"))
    private User user;

    @Column(name = "subscription_id")
    private UUID subscriptionId;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    @Column(name = "used_storage_bytes", nullable = false)
    private long usedStorageBytes;

    @Column(name = "reserved_storage_bytes", nullable = false)
    private long reservedStorageBytes;

    @Column(name = "used_transcription_seconds", nullable = false)
    private long usedTranscriptionSeconds;

    @Column(name = "reserved_transcription_seconds", nullable = false)
    private long reservedTranscriptionSeconds;

    @Column(name = "meetings_processed_count", nullable = false)
    private int meetingsProcessedCount;

    @Column(name = "last_reconciled_at")
    private Instant lastReconciledAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
