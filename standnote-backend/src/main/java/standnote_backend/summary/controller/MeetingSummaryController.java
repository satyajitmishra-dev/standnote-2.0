package standnote_backend.summary.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.summary.dto.CreateSummaryRequestDto;
import standnote_backend.summary.dto.MeetingSummaryResponseDto;
import standnote_backend.summary.service.MeetingSummaryService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class MeetingSummaryController {

    private final MeetingSummaryService meetingSummaryService;

    @PostMapping("/transcriptions/{transcriptionId}/summaries")
    public ResponseEntity<MeetingSummaryResponseDto> createSummary(
            @PathVariable UUID transcriptionId,
            @Valid @RequestBody(required = false) CreateSummaryRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingSummaryResponseDto response = meetingSummaryService.createSummary(transcriptionId, currentUserId, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/meetings/{meetingId}/summary")
    public ResponseEntity<MeetingSummaryResponseDto> getMeetingSummary(
            @PathVariable UUID meetingId,
            @RequestParam(required = false) Integer version,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingSummaryResponseDto response = meetingSummaryService.getLatestMeetingSummary(meetingId, currentUserId, version);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/summaries/{summaryId}")
    public ResponseEntity<MeetingSummaryResponseDto> getSummaryById(
            @PathVariable UUID summaryId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingSummaryResponseDto response = meetingSummaryService.getSummaryById(summaryId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/summaries/{summaryId}/regenerate")
    public ResponseEntity<MeetingSummaryResponseDto> regenerateSummary(
            @PathVariable UUID summaryId,
            @Valid @RequestBody(required = false) CreateSummaryRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingSummaryResponseDto response = meetingSummaryService.regenerateSummary(summaryId, currentUserId, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @DeleteMapping("/summaries/{summaryId}")
    public ResponseEntity<Void> deleteSummary(
            @PathVariable UUID summaryId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        meetingSummaryService.deleteSummary(summaryId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}

