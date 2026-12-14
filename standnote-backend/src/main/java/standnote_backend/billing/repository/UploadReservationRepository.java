package standnote_backend.billing.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import standnote_backend.billing.entity.UploadReservation;
import standnote_backend.billing.enums.UploadReservationStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UploadReservationRepository extends JpaRepository<UploadReservation, UUID> {

    Optional<UploadReservation> findByIdempotencyKey(String idempotencyKey);

    Optional<UploadReservation> findByIdAndRecordingSessionId(UUID id, UUID recordingSessionId);

    List<UploadReservation> findByStatusInAndExpiresAtBefore(
            Collection<UploadReservationStatus> statuses, Instant cutoff);

    List<UploadReservation> findByRecordingSessionIdAndStatusIn(
            UUID recordingSessionId, Collection<UploadReservationStatus> statuses);
}
