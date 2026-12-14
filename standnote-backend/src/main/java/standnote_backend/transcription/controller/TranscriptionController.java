package standnote_backend.transcription.controller;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.transcription.dto.StartTranscriptionRequestDto;
import standnote_backend.transcription.dto.TranscriptSegmentResponseDto;
import standnote_backend.transcription.dto.TranscriptionResponseDto;
import standnote_backend.transcription.service.TranscriptionService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class TranscriptionController {

    private final TranscriptionService transcriptionService;

    @PostMapping("/recordings/{recordingId}/transcriptions")
    public ResponseEntity<TranscriptionResponseDto> startTranscription(
            @PathVariable UUID recordingId,
            @Valid @RequestBody(required = false) StartTranscriptionRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        TranscriptionResponseDto response = transcriptionService.startTranscription(recordingId, currentUserId, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/recordings/{recordingId}/transcriptions")
    public ResponseEntity<List<TranscriptionResponseDto>> listTranscriptionsForRecording(
            @PathVariable UUID recordingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        List<TranscriptionResponseDto> response = transcriptionService.listTranscriptionsForRecording(recordingId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/transcriptions/{transcriptionId}")
    public ResponseEntity<TranscriptionResponseDto> getTranscription(
            @PathVariable UUID transcriptionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        TranscriptionResponseDto response = transcriptionService.getTranscriptionDetails(transcriptionId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/transcriptions/{transcriptionId}/segments")
    public ResponseEntity<Page<TranscriptSegmentResponseDto>> getTranscriptionSegments(
            @PathVariable UUID transcriptionId,
            @PageableDefault(size = 50, sort = "sequenceNumber", direction = Sort.Direction.ASC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<TranscriptSegmentResponseDto> response = transcriptionService.listSegments(transcriptionId, currentUserId, pageable);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/transcriptions/{transcriptionId}/retry")
    public ResponseEntity<TranscriptionResponseDto> retryTranscription(
            @PathVariable UUID transcriptionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        TranscriptionResponseDto response = transcriptionService.retryTranscription(transcriptionId, currentUserId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}

