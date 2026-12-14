package standnote_backend.meeting.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.service.QuotaEnforcementService;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.dtos.meetings.CreateMeetingRequestDto;
import standnote_backend.dtos.meetings.MeetingResponseDto;
import standnote_backend.dtos.meetings.UpdateMeetingRequestDto;
import standnote_backend.dtos.meetings.UpdateMeetingStatusRequestDto;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;
import standnote_backend.meeting.exception.InvalidMeetingLifecycleException;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.meeting.repository.MeetingSpecification;
import standnote_backend.repository.OrganizationRepository;
import standnote_backend.repository.UserRepository;
import standnote_backend.service.TenantSecurityService;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final TenantSecurityService tenantSecurityService;
    private final QuotaEnforcementService quotaEnforcementService;

    /**
     * Creates a new meeting under the specified organization.
     * Accessible by OWNER, ADMIN, and MEMBER roles (VIEWER is read-only).
     */
    @Transactional
    public MeetingResponseDto createMeeting(UUID organizationId, UUID currentUserId, CreateMeetingRequestDto request) {
        // Enforce membership and non-viewer role
        tenantSecurityService.requireRole(organizationId, currentUserId,
                OrganizationRole.OWNER, OrganizationRole.ADMIN, OrganizationRole.MEMBER);
        quotaEnforcementService.enforceMeetingCreationAllowed(organizationId);

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found"));

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Authenticated user not found"));

        Meeting meeting = Meeting.builder()
                .organization(organization)
                .createdBy(user)
                .title(request.getTitle().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .meetingUrl(request.getMeetingUrl() != null ? request.getMeetingUrl().trim() : null)
                .platform(request.getPlatform())
                .status(MeetingStatus.SCHEDULED)
                .scheduledAt(request.getScheduledAt())
                .build();

        Meeting savedMeeting = meetingRepository.save(meeting);
        log.info("Meeting created successfully: id={}, orgId={}, createdBy={}",
                savedMeeting.getId(), organizationId, currentUserId);

        return MeetingResponseDto.fromEntity(savedMeeting);
    }

    /**
     * Lists meetings belonging to the organization with optional filtering and pagination.
     * Accessible to all organization members (OWNER, ADMIN, MEMBER, VIEWER).
     */
    @Transactional(readOnly = true)
    public Page<MeetingResponseDto> listMeetings(
            UUID organizationId,
            UUID currentUserId,
            MeetingStatus status,
            MeetingPlatform platform,
            Instant startDate,
            Instant endDate,
            Pageable pageable) {

        tenantSecurityService.requireMembership(organizationId, currentUserId);

        Specification<Meeting> spec = MeetingSpecification.withFilters(
                organizationId, status, platform, startDate, endDate);

        Page<Meeting> meetingsPage = meetingRepository.findAll(spec, pageable);
        return meetingsPage.map(MeetingResponseDto::fromEntity);
    }

    /**
     * Retrieves meeting details by ID within the organization boundary.
     * IDOR-safe: verified by checking both membership and organizationId.
     */
    @Transactional(readOnly = true)
    public MeetingResponseDto getMeetingDetails(UUID organizationId, UUID meetingId, UUID currentUserId) {
        tenantSecurityService.requireMembership(organizationId, currentUserId);

        Meeting meeting = meetingRepository.findByIdAndOrganizationIdWithCreator(meetingId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        return MeetingResponseDto.fromEntity(meeting);
    }

    /**
     * Updates meeting metadata.
     * Accessible by OWNER, ADMIN, or the creator of the meeting (with MEMBER role).
     * Prevents modifying organizationId, createdBy, or status.
     */
    @Transactional
    public MeetingResponseDto updateMeeting(UUID organizationId, UUID meetingId, UUID currentUserId, UpdateMeetingRequestDto request) {
        OrganizationMember member = tenantSecurityService.requireMembership(organizationId, currentUserId);

        Meeting meeting = meetingRepository.findByIdAndOrganizationIdWithCreator(meetingId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = meeting.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: you do not have permission to update this meeting");
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            meeting.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            meeting.setDescription(request.getDescription().trim());
        }
        if (request.getMeetingUrl() != null) {
            meeting.setMeetingUrl(request.getMeetingUrl().trim());
        }
        if (request.getPlatform() != null) {
            meeting.setPlatform(request.getPlatform());
        }
        if (request.getScheduledAt() != null) {
            meeting.setScheduledAt(request.getScheduledAt());
        }

        Meeting updatedMeeting = meetingRepository.save(meeting);
        log.info("Meeting metadata updated: id={}, orgId={}, updatedBy={}", meetingId, organizationId, currentUserId);

        return MeetingResponseDto.fromEntity(updatedMeeting);
    }

    /**
     * Manages meeting lifecycle transitions.
     * Allowed:
     *   SCHEDULED -> IN_PROGRESS
     *   SCHEDULED -> CANCELLED
     *   IN_PROGRESS -> COMPLETED
     */
    @Transactional
    public MeetingResponseDto updateMeetingStatus(
            UUID organizationId,
            UUID meetingId,
            UUID currentUserId,
            UpdateMeetingStatusRequestDto request) {

        OrganizationMember member = tenantSecurityService.requireMembership(organizationId, currentUserId);

        Meeting meeting = meetingRepository.findByIdAndOrganizationIdWithCreator(meetingId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = meeting.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to update meeting status");
        }

        MeetingStatus currentStatus = meeting.getStatus();
        MeetingStatus targetStatus = request.getStatus();

        if (currentStatus == targetStatus) {
            throw new InvalidMeetingLifecycleException("Meeting is already in status " + currentStatus);
        }

        switch (currentStatus) {
            case SCHEDULED -> {
                if (targetStatus == MeetingStatus.IN_PROGRESS) {
                    meeting.setStatus(MeetingStatus.IN_PROGRESS);
                    meeting.setStartedAt(Instant.now());
                } else if (targetStatus == MeetingStatus.CANCELLED) {
                    meeting.setStatus(MeetingStatus.CANCELLED);
                } else if (targetStatus == MeetingStatus.COMPLETED) {
                    throw new InvalidMeetingLifecycleException("A scheduled meeting cannot be marked COMPLETED directly without being started");
                } else {
                    throw new InvalidMeetingLifecycleException(String.format("Invalid lifecycle transition from %s to %s", currentStatus, targetStatus));
                }
            }
            case IN_PROGRESS -> {
                if (targetStatus == MeetingStatus.COMPLETED) {
                    meeting.setStatus(MeetingStatus.COMPLETED);
                    Instant endedAt = Instant.now();
                    if (meeting.getStartedAt() != null && endedAt.isBefore(meeting.getStartedAt())) {
                        throw new InvalidMeetingLifecycleException("Ended timestamp cannot be before started timestamp");
                    }
                    meeting.setEndedAt(endedAt);
                } else {
                    throw new InvalidMeetingLifecycleException(String.format("An in-progress meeting cannot transition to %s (only COMPLETED is allowed)", targetStatus));
                }
            }
            case COMPLETED -> throw new InvalidMeetingLifecycleException("A completed meeting cannot change status");
            case CANCELLED -> throw new InvalidMeetingLifecycleException("A cancelled meeting cannot be restarted");
        }

        Meeting updatedMeeting = meetingRepository.save(meeting);
        log.info("Meeting status transitioned from {} to {}: id={}, orgId={}",
                currentStatus, targetStatus, meetingId, organizationId);

        return MeetingResponseDto.fromEntity(updatedMeeting);
    }

    /**
     * Deletes a meeting within an organization.
     * Restricted to OWNER and ADMIN roles.
     */
    @Transactional
    public void deleteMeeting(UUID organizationId, UUID meetingId, UUID currentUserId) {
        tenantSecurityService.requireAdminOrOwner(organizationId, currentUserId);

        Meeting meeting = meetingRepository.findByIdAndOrganizationId(meetingId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        meetingRepository.delete(meeting);
        log.info("Meeting deleted: id={}, orgId={}, deletedBy={}", meetingId, organizationId, currentUserId);
    }
}

