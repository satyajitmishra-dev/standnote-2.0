package standnote_backend.recording.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.enums.RecordingStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RecordingSessionRepository extends JpaRepository<RecordingSession, UUID> {

    @Query(value = "SELECT r FROM RecordingSession r JOIN FETCH r.createdBy WHERE r.meeting.id = :meetingId AND r.organization.id = :organizationId",
           countQuery = "SELECT count(r) FROM RecordingSession r WHERE r.meeting.id = :meetingId AND r.organization.id = :organizationId")
    Page<RecordingSession> findByMeetingIdAndOrganizationIdWithCreator(
            @Param("meetingId") UUID meetingId,
            @Param("organizationId") UUID organizationId,
            Pageable pageable);

    @Query("SELECT r FROM RecordingSession r JOIN FETCH r.createdBy JOIN FETCH r.meeting JOIN FETCH r.organization WHERE r.id = :id")
    Optional<RecordingSession> findByIdWithDetails(@Param("id") UUID id);

    @Query("SELECT r FROM RecordingSession r JOIN FETCH r.createdBy JOIN FETCH r.meeting JOIN FETCH r.organization WHERE r.id = :id AND r.organization.id = :organizationId")
    Optional<RecordingSession> findByIdAndOrganizationIdWithDetails(@Param("id") UUID id, @Param("organizationId") UUID organizationId);

    List<RecordingSession> findByMeetingIdOrderByCreatedAtDesc(UUID meetingId);

    boolean existsByMeetingIdAndStatusIn(UUID meetingId, Collection<RecordingStatus> statuses);
}

