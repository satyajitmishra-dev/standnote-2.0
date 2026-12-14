package standnote_backend.actionitem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.actionitem.entity.ActionExtractionJob;
import standnote_backend.actionitem.enums.ExtractionStatus;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ActionExtractionJobRepository extends JpaRepository<ActionExtractionJob, UUID> {

    @Query("SELECT j FROM ActionExtractionJob j JOIN FETCH j.meeting m JOIN FETCH m.organization WHERE j.id = :id")
    Optional<ActionExtractionJob> findByIdWithDetails(@Param("id") UUID id);

    boolean existsByMeetingIdAndStatusIn(UUID meetingId, Collection<ExtractionStatus> statuses);

    Optional<ActionExtractionJob> findTopByMeetingIdOrderByCreatedAtDesc(UUID meetingId);
}

