package standnote_backend.actionitem.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.actionitem.dto.ActionExtractionJobResponseDto;
import standnote_backend.actionitem.dto.ActionItemResponseDto;
import standnote_backend.actionitem.dto.UpdateActionItemRequestDto;
import standnote_backend.actionitem.entity.ActionExtractionJob;
import standnote_backend.actionitem.entity.ActionItem;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;
import standnote_backend.actionitem.enums.ExtractionStatus;
import standnote_backend.actionitem.repository.ActionExtractionJobRepository;
import standnote_backend.actionitem.repository.ActionItemRepository;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.repository.OrganizationMemberRepository;
import standnote_backend.repository.UserRepository;
import standnote_backend.service.TenantSecurityService;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;
import standnote_backend.transcription.repository.TranscriptionRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActionItemService {

    private final ActionItemRepository actionItemRepository;
    private final ActionExtractionJobRepository jobRepository;
    private final MeetingRepository meetingRepository;
    private final RecordingSessionRepository recordingSessionRepository;
    private final TranscriptionRepository transcriptionRepository;
    private final UserRepository userRepository;
    private final OrganizationMemberRepository memberRepository;
    private final TenantSecurityService tenantSecurityService;
    private final ActionExtractionAsyncProcessor asyncProcessor;

    /**
     * Initiates asynchronous AI action item, decision, and question extraction for a meeting.
     */
    public ActionExtractionJobResponseDto triggerExtraction(UUID meetingId, UUID currentUserId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        UUID orgId = meeting.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot trigger action item extraction");
        }

        // Verify that a completed transcription exists for this meeting
        List<RecordingSession> sessions = recordingSessionRepository.findByMeetingIdOrderByCreatedAtDesc(meetingId);
        boolean hasCompletedTranscription = false;
        for (RecordingSession s : sessions) {
            if (transcriptionRepository.existsByRecordingSessionIdAndStatusIn(s.getId(), List.of(TranscriptionStatus.COMPLETED))) {
                hasCompletedTranscription = true;
                break;
            }
        }
        if (!hasCompletedTranscription) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot extract action items: meeting has no completed transcription");
        }

        // Prevent duplicate concurrent extraction
        boolean activeExists = jobRepository.existsByMeetingIdAndStatusIn(
                meetingId, List.of(ExtractionStatus.PENDING, ExtractionStatus.PROCESSING));
        if (activeExists) {
            throw new ApiException(HttpStatus.CONFLICT, "An action item extraction job is already in progress for this meeting");
        }

        ActionExtractionJob job = ActionExtractionJob.builder()
                .meeting(meeting)
                .status(ExtractionStatus.PENDING)
                .build();

        job = jobRepository.saveAndFlush(job);
        log.info("Created extraction job id={} for meetingId={}", job.getId(), meetingId);

        asyncProcessor.processExtractionAsync(job.getId(), meetingId, currentUserId);

        return ActionExtractionJobResponseDto.fromEntity(job);
    }

    /**
     * Lists action items for a meeting with pagination and optional status, priority, and date filters.
     */
    @Transactional(readOnly = true)
    public Page<ActionItemResponseDto> listActionItems(
            UUID meetingId,
            UUID currentUserId,
            ActionItemStatus status,
            ActionPriority priority,
            UUID assigneeUserId,
            LocalDate dueBefore,
            LocalDate dueAfter,
            Pageable pageable) {

        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);

        Specification<ActionItem> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("meeting").get("id"), meetingId));

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (assigneeUserId != null) {
                predicates.add(cb.equal(root.get("assigneeUser").get("id"), assigneeUserId));
            }
            if (dueBefore != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dueDate"), dueBefore));
            }
            if (dueAfter != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dueDate"), dueAfter));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return actionItemRepository.findAll(spec, pageable).map(ActionItemResponseDto::fromEntity);
    }

    /**
     * Updates an action item's details. Marks isManuallyEdited=true to protect from regeneration overwriting.
     */
    @Transactional
    public ActionItemResponseDto updateActionItem(UUID actionItemId, UUID currentUserId, UpdateActionItemRequestDto request) {
        ActionItem item = actionItemRepository.findByIdWithDetails(actionItemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Action item not found"));

        UUID orgId = item.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot edit action items");
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            item.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            item.setDescription(request.getDescription().trim());
        }
        if (request.getPriority() != null) {
            item.setPriority(request.getPriority());
        }
        if (request.getDueDate() != null) {
            item.setDueDate(request.getDueDate());
        }
        if (request.getAssigneeName() != null) {
            item.setAssigneeName(request.getAssigneeName().trim());
        }
        if (request.getAssigneeUserId() != null) {
            // Verify assigned user belongs to the organization
            if (!memberRepository.existsByOrganizationIdAndUserId(orgId, request.getAssigneeUserId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Assigned user is not a member of this organization");
            }
            User assignee = userRepository.findById(request.getAssigneeUserId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Assignee user not found"));
            item.setAssigneeUser(assignee);
            item.setAssigneeName(assignee.getFullName());
        }

        item.setIsManuallyEdited(true);
        item = actionItemRepository.save(item);
        log.info("Action item {} updated by userId={}", actionItemId, currentUserId);

        return ActionItemResponseDto.fromEntity(item);
    }

    /**
     * Updates action item status, recording or clearing completedAt timestamp.
     */
    @Transactional
    public ActionItemResponseDto updateActionItemStatus(UUID actionItemId, UUID currentUserId, ActionItemStatus newStatus) {
        ActionItem item = actionItemRepository.findByIdWithDetails(actionItemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Action item not found"));

        UUID orgId = item.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot change task status");
        }

        item.setStatus(newStatus);
        if (newStatus == ActionItemStatus.COMPLETED) {
            item.setCompletedAt(Instant.now());
        } else {
            item.setCompletedAt(null);
        }

        item = actionItemRepository.save(item);
        log.info("Action item {} status updated to {} by userId={}", actionItemId, newStatus, currentUserId);

        return ActionItemResponseDto.fromEntity(item);
    }

    /**
     * Deletes an action item.
     */
    @Transactional
    public void deleteActionItem(UUID actionItemId, UUID currentUserId) {
        ActionItem item = actionItemRepository.findByIdWithDetails(actionItemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Action item not found"));

        UUID orgId = item.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot delete action items");
        }

        actionItemRepository.delete(item);
        log.info("Deleted action item id={} by userId={}", actionItemId, currentUserId);
    }
}

