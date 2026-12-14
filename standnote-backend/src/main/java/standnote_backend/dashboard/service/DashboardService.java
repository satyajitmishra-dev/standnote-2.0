package standnote_backend.dashboard.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.actionitem.entity.ActionItem;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;
import standnote_backend.actionitem.repository.ActionItemRepository;
import standnote_backend.dashboard.dto.DashboardActionItemResponseDto;
import standnote_backend.dashboard.dto.DashboardOverviewResponseDto;
import standnote_backend.dashboard.dto.MeetingActivityResponseDto;
import standnote_backend.dashboard.dto.MeetingSearchResponseDto;
import standnote_backend.dashboard.dto.OrganizationInsightsResponseDto;
import standnote_backend.dashboard.dto.RecentMeetingResponseDto;
import standnote_backend.dashboard.dto.UpcomingMeetingResponseDto;
import standnote_backend.dashboard.repository.DashboardActionItemSpecification;
import standnote_backend.dashboard.repository.DashboardRepository;
import standnote_backend.dashboard.repository.MeetingSearchSpecification;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.recording.enums.RecordingStatus;
import standnote_backend.service.TenantSecurityService;
import standnote_backend.transcription.enums.TranscriptionStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final TenantSecurityService tenantSecurityService;
    private final DashboardRepository dashboardRepository;
    private final MeetingRepository meetingRepository;
    private final ActionItemRepository actionItemRepository;

    /**
     * Aggregates high-level organizational counters for the dashboard overview.
     */
    public DashboardOverviewResponseDto getOverview(UUID organizationId, UUID currentUserId) {
        tenantSecurityService.requireMembership(organizationId, currentUserId);
        log.debug("Fetching dashboard overview for organizationId={}", organizationId);
        return dashboardRepository.getOverview(organizationId);
    }

    /**
     * Returns paginated recent meetings with summary availability, recording status, and transcription status.
     */
    public Page<RecentMeetingResponseDto> getRecentMeetings(UUID organizationId, UUID currentUserId, Pageable pageable) {
        tenantSecurityService.requireMembership(organizationId, currentUserId);
        log.debug("Fetching recent meetings for organizationId={}, page={}", organizationId, pageable.getPageNumber());

        Page<Meeting> page = meetingRepository.findRecentMeetings(organizationId, pageable);
        if (page.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        List<UUID> meetingIds = page.getContent().stream().map(Meeting::getId).toList();

        // Batch queries to avoid N+1 overhead
        Set<UUID> hasSummarySet = dashboardRepository.findMeetingsWithSummary(meetingIds);
        Map<UUID, RecordingStatus> recordingStatusMap = dashboardRepository.findLatestRecordingStatuses(meetingIds);
        Map<UUID, TranscriptionStatus> transcriptionStatusMap = dashboardRepository.findLatestTranscriptionStatuses(meetingIds);

        List<RecentMeetingResponseDto> dtos = page.getContent().stream()
                .map(m -> RecentMeetingResponseDto.builder()
                        .meetingId(m.getId())
                        .title(m.getTitle())
                        .status(m.getStatus())
                        .platform(m.getPlatform())
                        .scheduledAt(m.getScheduledAt())
                        .createdAt(m.getCreatedAt())
                        .hasSummary(hasSummarySet.contains(m.getId()))
                        .hasRecording(recordingStatusMap.containsKey(m.getId()))
                        .recordingStatus(recordingStatusMap.get(m.getId()))
                        .transcriptionStatus(transcriptionStatusMap.get(m.getId()))
                        .build())
                .toList();

        return new PageImpl<>(dtos, pageable, page.getTotalElements());
    }

    /**
     * Returns future scheduled meetings, sorted ascending by scheduled time.
     */
    public Page<UpcomingMeetingResponseDto> getUpcomingMeetings(UUID organizationId, UUID currentUserId, Pageable pageable) {
        tenantSecurityService.requireMembership(organizationId, currentUserId);
        log.debug("Fetching upcoming meetings for organizationId={}", organizationId);

        Page<Meeting> page = meetingRepository.findUpcomingMeetings(organizationId, Instant.now(), pageable);

        return page.map(m -> UpcomingMeetingResponseDto.builder()
                .meetingId(m.getId())
                .title(m.getTitle())
                .platform(m.getPlatform())
                .status(m.getStatus())
                .scheduledAt(m.getScheduledAt())
                .description(m.getDescription())
                .createdById(m.getCreatedBy() != null ? m.getCreatedBy().getId() : null)
                .createdByName(m.getCreatedBy() != null ? m.getCreatedBy().getFullName() : null)
                .build());
    }

    /**
     * Returns paginated pending and overdue action items with multi-criteria server-side filtering.
     */
    public Page<DashboardActionItemResponseDto> getActionItems(
            UUID organizationId,
            UUID currentUserId,
            ActionItemStatus status,
            ActionPriority priority,
            UUID assigneeUserId,
            LocalDate dueDate,
            Boolean overdueOnly,
            Pageable pageable) {

        tenantSecurityService.requireMembership(organizationId, currentUserId);
        log.debug("Fetching dashboard action items for organizationId={}, overdueOnly={}", organizationId, overdueOnly);

        Specification<ActionItem> spec = DashboardActionItemSpecification.withFilters(
                organizationId, status, priority, assigneeUserId, dueDate, overdueOnly);

        Page<ActionItem> page = actionItemRepository.findAll(spec, pageable);
        return page.map(DashboardActionItemResponseDto::fromEntity);
    }

    /**
     * Aggregates meeting activity in time-bucketed intervals (day, week, month).
     */
    public List<MeetingActivityResponseDto> getActivity(
            UUID organizationId,
            UUID currentUserId,
            LocalDate startDate,
            LocalDate endDate,
            String interval) {

        tenantSecurityService.requireMembership(organizationId, currentUserId);

        // Normalize & validate interval
        String normalizedInterval = (interval == null || interval.isBlank()) ? "day" : interval.trim().toLowerCase();
        if (!List.of("day", "week", "month").contains(normalizedInterval)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid interval: must be 'day', 'week', or 'month'");
        }

        // Default & validate date bounds
        if (endDate == null) {
            endDate = LocalDate.now(ZoneOffset.UTC);
        }
        if (startDate == null) {
            startDate = switch (normalizedInterval) {
                case "month" -> endDate.minusMonths(11);
                case "week" -> endDate.minusWeeks(11);
                default -> endDate.minusDays(29);
            };
        }

        if (startDate.isAfter(endDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "startDate cannot be after endDate");
        }

        if (ChronoUnit.DAYS.between(startDate, endDate) > 366) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Date range cannot exceed 366 days");
        }

        Instant startInstant = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endInstant = endDate.atTime(LocalTime.MAX).atZone(ZoneOffset.UTC).toInstant();

        log.debug("Fetching activity buckets for organizationId={}, interval={}, range=[{}, {}]",
                organizationId, normalizedInterval, startDate, endDate);

        return dashboardRepository.getActivityBuckets(organizationId, startInstant, endInstant, normalizedInterval);
    }

    /**
     * Aggregates organization performance metrics and completion rates.
     */
    public OrganizationInsightsResponseDto getInsights(UUID organizationId, UUID currentUserId) {
        tenantSecurityService.requireMembership(organizationId, currentUserId);
        log.debug("Fetching insights for organizationId={}", organizationId);
        return dashboardRepository.getInsights(organizationId);
    }

    /**
     * Executes organization-scoped keyword search by meeting title with optional filters.
     */
    public Page<MeetingSearchResponseDto> searchMeetings(
            UUID organizationId,
            UUID currentUserId,
            String query,
            MeetingStatus status,
            MeetingPlatform platform,
            Instant startDate,
            Instant endDate,
            Pageable pageable) {

        tenantSecurityService.requireMembership(organizationId, currentUserId);

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "startDate cannot be after endDate");
        }

        log.debug("Searching meetings for organizationId={}, query='{}'", organizationId, query);

        Specification<Meeting> spec = MeetingSearchSpecification.withSearchFilters(
                organizationId, query, status, platform, startDate, endDate);

        Page<Meeting> page = meetingRepository.findAll(spec, pageable);
        return page.map(MeetingSearchResponseDto::fromEntity);
    }
}
