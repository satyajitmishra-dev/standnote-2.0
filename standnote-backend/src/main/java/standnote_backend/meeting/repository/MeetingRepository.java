package standnote_backend.meeting.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.meeting.entity.Meeting;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, UUID>, JpaSpecificationExecutor<Meeting> {

    Optional<Meeting> findByIdAndOrganizationId(UUID id, UUID organizationId);

    @Query("SELECT m FROM Meeting m JOIN FETCH m.createdBy WHERE m.id = :id AND m.organization.id = :organizationId")
    Optional<Meeting> findByIdAndOrganizationIdWithCreator(@Param("id") UUID id, @Param("organizationId") UUID organizationId);

    boolean existsByIdAndOrganizationId(UUID id, UUID organizationId);

    @Query(value = "SELECT m FROM Meeting m JOIN FETCH m.createdBy WHERE m.organization.id = :organizationId AND m.scheduledAt >= :now AND m.status NOT IN (standnote_backend.meeting.enums.MeetingStatus.CANCELLED, standnote_backend.meeting.enums.MeetingStatus.COMPLETED) ORDER BY m.scheduledAt ASC",
           countQuery = "SELECT count(m) FROM Meeting m WHERE m.organization.id = :organizationId AND m.scheduledAt >= :now AND m.status NOT IN (standnote_backend.meeting.enums.MeetingStatus.CANCELLED, standnote_backend.meeting.enums.MeetingStatus.COMPLETED)")
    Page<Meeting> findUpcomingMeetings(@Param("organizationId") UUID organizationId, @Param("now") Instant now, Pageable pageable);

    @Query(value = "SELECT m FROM Meeting m JOIN FETCH m.createdBy WHERE m.organization.id = :organizationId",
           countQuery = "SELECT count(m) FROM Meeting m WHERE m.organization.id = :organizationId")
    Page<Meeting> findRecentMeetings(@Param("organizationId") UUID organizationId, Pageable pageable);
}

