package standnote_backend.decision.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.decision.entity.MeetingDecision;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingDecisionRepository extends JpaRepository<MeetingDecision, UUID> {

    @Query("SELECT d FROM MeetingDecision d " +
           "JOIN FETCH d.meeting m " +
           "JOIN FETCH d.organization o " +
           "LEFT JOIN FETCH d.sourceTranscriptSegment s " +
           "WHERE d.id = :id")
    Optional<MeetingDecision> findByIdWithDetails(@Param("id") UUID id);

    List<MeetingDecision> findByMeetingIdOrderByCreatedAtAsc(UUID meetingId);

    void deleteByMeetingId(UUID meetingId);
}

