package standnote_backend.email.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.email.entity.EmailOutbox;
import standnote_backend.email.enums.EmailDeliveryStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, UUID> {

    Optional<EmailOutbox> findByIdempotencyKey(String idempotencyKey);

    Optional<EmailOutbox> findTopByRelatedResourceIdOrderByCreatedAtDesc(UUID relatedResourceId);

    List<EmailOutbox> findByRelatedResourceIdAndDeliveryStatusIn(
            UUID relatedResourceId,
            List<EmailDeliveryStatus> statuses
    );

    @Query(
        value = """
            SELECT * FROM email_outbox
            WHERE delivery_status IN ('QUEUED', 'RETRY_SCHEDULED')
              AND available_at <= :now
            ORDER BY available_at ASC, created_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """,
        nativeQuery = true
    )
    List<EmailOutbox> findAndLockClaimableEmails(
            @Param("now") Instant now,
            @Param("limit") int limit
    );

    @Query(
        value = """
            SELECT * FROM email_outbox
            WHERE delivery_status = 'SENDING'
              AND lease_expires_at IS NOT NULL
              AND lease_expires_at < :now
            ORDER BY lease_expires_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """,
        nativeQuery = true
    )
    List<EmailOutbox> findAndLockExpiredLeaseEmails(
            @Param("now") Instant now,
            @Param("limit") int limit
    );
}
