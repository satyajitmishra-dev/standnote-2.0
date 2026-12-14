package standnote_backend.transcription.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TranscriptionRepository extends JpaRepository<Transcription, UUID> {

    List<Transcription> findByRecordingSessionIdOrderByCreatedAtDesc(UUID recordingSessionId);

    @Query("SELECT t FROM Transcription t JOIN FETCH t.recordingSession r JOIN FETCH r.organization JOIN FETCH r.meeting WHERE t.id = :id")
    Optional<Transcription> findByIdWithDetails(@Param("id") UUID id);

    boolean existsByRecordingSessionIdAndStatusIn(UUID recordingSessionId, Collection<TranscriptionStatus> statuses);
}

