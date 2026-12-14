package standnote_backend.openquestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.actionitem.enums.QuestionStatus;
import standnote_backend.openquestion.entity.OpenQuestion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OpenQuestionRepository extends JpaRepository<OpenQuestion, UUID> {

    @Query("SELECT q FROM OpenQuestion q " +
           "JOIN FETCH q.meeting m " +
           "JOIN FETCH q.organization o " +
           "LEFT JOIN FETCH q.sourceTranscriptSegment s " +
           "LEFT JOIN FETCH q.resolvedBy u " +
           "WHERE q.id = :id")
    Optional<OpenQuestion> findByIdWithDetails(@Param("id") UUID id);

    List<OpenQuestion> findByMeetingIdOrderByCreatedAtAsc(UUID meetingId);

    List<OpenQuestion> findByMeetingIdAndStatusOrderByCreatedAtAsc(UUID meetingId, QuestionStatus status);

    void deleteByMeetingId(UUID meetingId);
}

