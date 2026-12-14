package standnote_backend.decision.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.decision.dto.MeetingDecisionResponseDto;
import standnote_backend.decision.dto.UpdateDecisionRequestDto;
import standnote_backend.decision.entity.MeetingDecision;
import standnote_backend.decision.repository.MeetingDecisionRepository;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.service.TenantSecurityService;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MeetingDecisionService {

    private final MeetingDecisionRepository decisionRepository;
    private final MeetingRepository meetingRepository;
    private final TenantSecurityService tenantSecurityService;

    @Transactional(readOnly = true)
    public List<MeetingDecisionResponseDto> listDecisions(UUID meetingId, UUID currentUserId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);

        return decisionRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId)
                .stream()
                .map(MeetingDecisionResponseDto::fromEntity)
                .toList();
    }

    @Transactional
    public MeetingDecisionResponseDto updateDecision(UUID decisionId, UUID currentUserId, UpdateDecisionRequestDto request) {
        MeetingDecision decision = decisionRepository.findByIdWithDetails(decisionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Decision not found"));

        UUID orgId = decision.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot edit meeting decisions");
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            decision.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            decision.setDescription(request.getDescription().trim());
        }

        decision = decisionRepository.save(decision);
        return MeetingDecisionResponseDto.fromEntity(decision);
    }

    @Transactional
    public void deleteDecision(UUID decisionId, UUID currentUserId) {
        MeetingDecision decision = decisionRepository.findByIdWithDetails(decisionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Decision not found"));

        UUID orgId = decision.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot delete meeting decisions");
        }

        decisionRepository.delete(decision);
        log.info("Deleted meeting decision id={} by userId={}", decisionId, currentUserId);
    }
}

