package standnote_backend.summary.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.summary.entity.MeetingSummary;
import standnote_backend.summary.enums.SummaryStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingSummaryRepository extends JpaRepository<MeetingSummary, UUID> {

    @Query("SELECT s FROM MeetingSummary s JOIN FETCH s.meeting m JOIN FETCH m.organization JOIN FETCH s.transcription WHERE s.id = :id")
    Optional<MeetingSummary> findByIdWithDetails(@Param("id") UUID id);

    @Query("SELECT s FROM MeetingSummary s JOIN FETCH s.meeting m JOIN FETCH m.organization JOIN FETCH s.transcription WHERE s.meeting.id = :meetingId AND s.isCurrent = true")
    Optional<MeetingSummary> findCurrentByMeetingIdWithDetails(@Param("meetingId") UUID meetingId);

    Optional<MeetingSummary> findByMeetingIdAndVersion(UUID meetingId, Integer version);

    List<MeetingSummary> findByMeetingIdOrderByVersionDesc(UUID meetingId);

    List<MeetingSummary> findByTranscriptionIdOrderByVersionDesc(UUID transcriptionId);

    Optional<MeetingSummary> findTopByMeetingIdOrderByVersionDesc(UUID meetingId);

    boolean existsByTranscriptionIdAndStatusIn(UUID transcriptionId, Collection<SummaryStatus> statuses);

    @Modifying
    @Query("UPDATE MeetingSummary s SET s.isCurrent = false WHERE s.meeting.id = :meetingId")
    void markAllAsNonCurrentForMeeting(@Param("meetingId") UUID meetingId);
}

