package standnote_backend.actionitem.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.actionitem.entity.ActionItem;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ActionItemRepository extends JpaRepository<ActionItem, UUID>, JpaSpecificationExecutor<ActionItem> {

    @Query("SELECT a FROM ActionItem a " +
           "JOIN FETCH a.meeting m " +
           "JOIN FETCH a.organization o " +
           "LEFT JOIN FETCH a.assigneeUser u " +
           "LEFT JOIN FETCH a.sourceTranscriptSegment s " +
           "WHERE a.id = :id")
    Optional<ActionItem> findByIdWithDetails(@Param("id") UUID id);

    Page<ActionItem> findByMeetingId(UUID meetingId, Pageable pageable);

    List<ActionItem> findByMeetingIdAndIsManuallyEditedFalse(UUID meetingId);

    long countByMeetingId(UUID meetingId);
}

