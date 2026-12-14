package standnote_backend.billing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import standnote_backend.billing.enums.UploadMode;
import standnote_backend.billing.enums.UploadReservationStatus;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.user.User;
import standnote_backend.recording.entity.RecordingSession;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "upload_reservations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "billing_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_upload_res_user"))
    private User billingUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false, foreignKey = @ForeignKey(name = "fk_upload_res_org"))
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recording_session_id", nullable = false, foreignKey = @ForeignKey(name = "fk_upload_res_recording"))
    private RecordingSession recordingSession;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 255)
    private String idempotencyKey;

    @Column(name = "object_key", nullable = false, length = 1024)
    private String objectKey;

    @Column(name = "provider_upload_id", length = 255)
    private String providerUploadId;

    @Enumerated(EnumType.STRING)
    @Column(name = "upload_mode", nullable = false, length = 30)
    @Builder.Default
    private UploadMode uploadMode = UploadMode.DIRECT_MULTIPART;

    @Column(name = "requested_bytes", nullable = false)
    private long requestedBytes;

    @Column(name = "confirmed_bytes")
    private Long confirmedBytes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private UploadReservationStatus status = UploadReservationStatus.RESERVED;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
