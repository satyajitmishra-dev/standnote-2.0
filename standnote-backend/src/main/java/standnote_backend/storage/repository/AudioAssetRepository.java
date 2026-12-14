package standnote_backend.storage.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.storage.entity.AudioAsset;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AudioAssetRepository extends JpaRepository<AudioAsset, UUID> {

    Optional<AudioAsset> findByRecordingSessionId(UUID recordingSessionId);

    @Query("SELECT a FROM AudioAsset a JOIN FETCH a.recordingSession r JOIN FETCH r.organization JOIN FETCH r.meeting WHERE a.recordingSession.id = :recordingSessionId")
    Optional<AudioAsset> findByRecordingSessionIdWithSessionDetails(@Param("recordingSessionId") UUID recordingSessionId);

    Optional<AudioAsset> findByObjectKey(String objectKey);

    boolean existsByRecordingSessionId(UUID recordingSessionId);

    void deleteByRecordingSessionId(UUID recordingSessionId);

    @Query("""
            SELECT COALESCE(SUM(a.fileSizeBytes), 0)
            FROM AudioAsset a
            WHERE a.deletionStatus = 'ACTIVE'
              AND a.recordingSession.organization.billingUser.id = :billingUserId
            """)
    long sumActiveFileSizeByBillingUserId(@Param("billingUserId") UUID billingUserId);

    List<AudioAsset> findByDeletionStatusAndRetentionExpiresAtBefore(String deletionStatus, Instant cutoff);
}

