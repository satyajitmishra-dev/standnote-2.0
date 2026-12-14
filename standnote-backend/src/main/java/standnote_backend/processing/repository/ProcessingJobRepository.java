package standnote_backend.processing.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.processing.enums.ProcessingJobStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcessingJobRepository extends JpaRepository<ProcessingJob, UUID> {

    Optional<ProcessingJob> findByIdempotencyKey(String idempotencyKey);

    @Query("""
        SELECT j FROM ProcessingJob j
        JOIN FETCH j.organization
        JOIN FETCH j.meeting m
        LEFT JOIN FETCH m.createdBy
        LEFT JOIN FETCH j.recordingSession
        LEFT JOIN FETCH j.triggeredBy
        WHERE j.id = :id
        """)
    Optional<ProcessingJob> findByIdWithDetails(@Param("id") UUID id);

    List<ProcessingJob> findByMeetingIdOrderByCreatedAtAsc(UUID meetingId);

    List<ProcessingJob> findByRecordingSessionIdOrderByCreatedAtAsc(UUID recordingSessionId);

    long countByStatus(ProcessingJobStatus status);

    @Query(
        value = """
            SELECT * FROM processing_jobs
            WHERE status IN ('PENDING', 'RETRY_SCHEDULED')
              AND available_at <= :now
            ORDER BY available_at ASC, created_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """,
        nativeQuery = true
    )
    List<ProcessingJob> findAndLockClaimableJobs(
            @Param("now") Instant now,
            @Param("limit") int limit
    );

    @Query(
        value = """
            SELECT * FROM processing_jobs
            WHERE status = 'PROCESSING'
              AND lease_expires_at IS NOT NULL
              AND lease_expires_at < :now
            ORDER BY lease_expires_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """,
        nativeQuery = true
    )
    List<ProcessingJob> findAndLockExpiredLeaseJobs(
            @Param("now") Instant now,
            @Param("limit") int limit
    );
}
