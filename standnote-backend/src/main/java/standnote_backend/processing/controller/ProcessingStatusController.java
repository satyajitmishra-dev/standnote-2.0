package standnote_backend.processing.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.processing.dto.MeetingProcessingStatusResponseDto;
import standnote_backend.processing.dto.ProcessingJobResponseDto;
import standnote_backend.processing.service.MeetingProcessingService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/meetings/{meetingId}")
public class ProcessingStatusController {

    private final MeetingProcessingService meetingProcessingService;

    @GetMapping("/processing-status")
    public ResponseEntity<MeetingProcessingStatusResponseDto> getProcessingStatus(
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(meetingProcessingService.getProcessingStatus(meetingId, currentUserId));
    }

    @GetMapping("/processing-jobs")
    public ResponseEntity<List<ProcessingJobResponseDto>> listProcessingJobs(
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(meetingProcessingService.listJobsForMeeting(meetingId, currentUserId));
    }

    @PostMapping("/processing/retry")
    public ResponseEntity<MeetingProcessingStatusResponseDto> retryProcessing(
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(meetingProcessingService.retryFailedJobs(meetingId, currentUserId));
    }

    @PostMapping("/processing/cancel")
    public ResponseEntity<MeetingProcessingStatusResponseDto> cancelProcessing(
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(meetingProcessingService.cancelPendingJobs(meetingId, currentUserId));
    }
}
