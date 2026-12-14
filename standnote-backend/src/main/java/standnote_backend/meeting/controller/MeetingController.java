package standnote_backend.meeting.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.dtos.meetings.CreateMeetingRequestDto;
import standnote_backend.dtos.meetings.MeetingResponseDto;
import standnote_backend.dtos.meetings.UpdateMeetingRequestDto;
import standnote_backend.dtos.meetings.UpdateMeetingStatusRequestDto;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;
import standnote_backend.meeting.service.MeetingService;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/meetings")
@RequiredArgsConstructor
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping
    public ResponseEntity<MeetingResponseDto> createMeeting(
            @PathVariable UUID organizationId,
            @Valid @RequestBody CreateMeetingRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingResponseDto response = meetingService.createMeeting(organizationId, currentUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<MeetingResponseDto>> listMeetings(
            @PathVariable UUID organizationId,
            @RequestParam(required = false) MeetingStatus status,
            @RequestParam(required = false) MeetingPlatform platform,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<MeetingResponseDto> response = meetingService.listMeetings(
                organizationId, currentUserId, status, platform, startDate, endDate, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{meetingId}")
    public ResponseEntity<MeetingResponseDto> getMeetingDetails(
            @PathVariable UUID organizationId,
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingResponseDto response = meetingService.getMeetingDetails(organizationId, meetingId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{meetingId}")
    public ResponseEntity<MeetingResponseDto> updateMeeting(
            @PathVariable UUID organizationId,
            @PathVariable UUID meetingId,
            @Valid @RequestBody UpdateMeetingRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingResponseDto response = meetingService.updateMeeting(organizationId, meetingId, currentUserId, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{meetingId}/status")
    public ResponseEntity<MeetingResponseDto> updateMeetingStatus(
            @PathVariable UUID organizationId,
            @PathVariable UUID meetingId,
            @Valid @RequestBody UpdateMeetingStatusRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingResponseDto response = meetingService.updateMeetingStatus(organizationId, meetingId, currentUserId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{meetingId}")
    public ResponseEntity<Void> deleteMeeting(
            @PathVariable UUID organizationId,
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        meetingService.deleteMeeting(organizationId, meetingId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}

