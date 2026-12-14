package standnote_backend.recording.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.recording.dto.RecordingSessionResponseDto;
import standnote_backend.recording.dto.UpdateRecordingStatusRequestDto;
import standnote_backend.recording.service.RecordingSessionService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class RecordingController {

    private final RecordingSessionService recordingSessionService;

    @PostMapping("/organizations/{organizationId}/meetings/{meetingId}/recordings")
    public ResponseEntity<RecordingSessionResponseDto> createRecordingSession(
            @PathVariable UUID organizationId,
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        RecordingSessionResponseDto response = recordingSessionService.createRecordingSession(
                organizationId, meetingId, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/recordings/{recordingId}/start")
    public ResponseEntity<RecordingSessionResponseDto> startRecording(
            @PathVariable UUID recordingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        RecordingSessionResponseDto response = recordingSessionService.startRecording(recordingId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/recordings/{recordingId}/stop")
    public ResponseEntity<RecordingSessionResponseDto> stopRecording(
            @PathVariable UUID recordingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        RecordingSessionResponseDto response = recordingSessionService.stopRecording(recordingId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/recordings/{recordingId}/cancel")
    public ResponseEntity<RecordingSessionResponseDto> cancelRecording(
            @PathVariable UUID recordingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        RecordingSessionResponseDto response = recordingSessionService.cancelRecording(recordingId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/recordings/{recordingId}/status")
    public ResponseEntity<RecordingSessionResponseDto> updateRecordingStatus(
            @PathVariable UUID recordingId,
            @Valid @RequestBody UpdateRecordingStatusRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        RecordingSessionResponseDto response = recordingSessionService.updateRecordingStatus(
                recordingId, currentUserId, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/organizations/{organizationId}/meetings/{meetingId}/recordings")
    public ResponseEntity<Page<RecordingSessionResponseDto>> listRecordingsForMeeting(
            @PathVariable UUID organizationId,
            @PathVariable UUID meetingId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<RecordingSessionResponseDto> response = recordingSessionService.listRecordingsForMeeting(
                organizationId, meetingId, currentUserId, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/recordings/{recordingId}")
    public ResponseEntity<RecordingSessionResponseDto> getRecordingDetails(
            @PathVariable UUID recordingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        RecordingSessionResponseDto response = recordingSessionService.getRecordingDetails(recordingId, currentUserId);
        return ResponseEntity.ok(response);
    }
}

