package standnote_backend.dashboard.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;
import standnote_backend.dashboard.dto.DashboardActionItemResponseDto;
import standnote_backend.dashboard.dto.DashboardOverviewResponseDto;
import standnote_backend.dashboard.dto.MeetingActivityResponseDto;
import standnote_backend.dashboard.dto.MeetingSearchResponseDto;
import standnote_backend.dashboard.dto.OrganizationInsightsResponseDto;
import standnote_backend.dashboard.dto.RecentMeetingResponseDto;
import standnote_backend.dashboard.dto.UpcomingMeetingResponseDto;
import standnote_backend.dashboard.service.DashboardService;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * 1. High-level dashboard counters and aggregated totals.
     */
    @GetMapping("/dashboard/overview")
    public ResponseEntity<DashboardOverviewResponseDto> getOverview(
            @PathVariable UUID organizationId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        DashboardOverviewResponseDto response = dashboardService.getOverview(organizationId, currentUserId);
        return ResponseEntity.ok(response);
    }

    /**
     * 2. Paginated recent meetings with summary availability, recording status, and transcription status.
     */
    @GetMapping("/dashboard/recent-meetings")
    public ResponseEntity<Page<RecentMeetingResponseDto>> getRecentMeetings(
            @PathVariable UUID organizationId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<RecentMeetingResponseDto> response = dashboardService.getRecentMeetings(organizationId, currentUserId, pageable);
        return ResponseEntity.ok(response);
    }

    /**
     * 3. Paginated upcoming future meetings sorted ascending by scheduled time.
     */
    @GetMapping("/dashboard/upcoming-meetings")
    public ResponseEntity<Page<UpcomingMeetingResponseDto>> getUpcomingMeetings(
            @PathVariable UUID organizationId,
            @PageableDefault(size = 10, sort = "scheduledAt", direction = Sort.Direction.ASC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<UpcomingMeetingResponseDto> response = dashboardService.getUpcomingMeetings(organizationId, currentUserId, pageable);
        return ResponseEntity.ok(response);
    }

    /**
     * 4. Paginated pending and overdue action items with status, priority, assignee, and due-date filters.
     */
    @GetMapping("/dashboard/action-items")
    public ResponseEntity<Page<DashboardActionItemResponseDto>> getActionItems(
            @PathVariable UUID organizationId,
            @RequestParam(required = false) ActionItemStatus status,
            @RequestParam(required = false) ActionPriority priority,
            @RequestParam(required = false) UUID assigneeUserId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
            @RequestParam(required = false, defaultValue = "false") Boolean overdueOnly,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<DashboardActionItemResponseDto> response = dashboardService.getActionItems(
                organizationId, currentUserId, status, priority, assigneeUserId, dueDate, overdueOnly, pageable);
        return ResponseEntity.ok(response);
    }

    /**
     * 5. Time-bucketed meeting activity analytics grouped by day, week, or month.
     */
    @GetMapping("/dashboard/activity")
    public ResponseEntity<List<MeetingActivityResponseDto>> getActivity(
            @PathVariable UUID organizationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false, defaultValue = "day") String interval,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        List<MeetingActivityResponseDto> response = dashboardService.getActivity(
                organizationId, currentUserId, startDate, endDate, interval);
        return ResponseEntity.ok(response);
    }

    /**
     * 6. Key organization performance metrics, completion rates, and active meeting time patterns.
     */
    @GetMapping("/dashboard/insights")
    public ResponseEntity<OrganizationInsightsResponseDto> getInsights(
            @PathVariable UUID organizationId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        OrganizationInsightsResponseDto response = dashboardService.getInsights(organizationId, currentUserId);
        return ResponseEntity.ok(response);
    }

    /**
     * 7. Keyword search by meeting title with optional status, platform, and date filters.
     */
    @GetMapping("/meetings/search")
    public ResponseEntity<Page<MeetingSearchResponseDto>> searchMeetings(
            @PathVariable UUID organizationId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) MeetingStatus status,
            @RequestParam(required = false) MeetingPlatform platform,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<MeetingSearchResponseDto> response = dashboardService.searchMeetings(
                organizationId, currentUserId, query, status, platform, startDate, endDate, pageable);
        return ResponseEntity.ok(response);
    }
}
