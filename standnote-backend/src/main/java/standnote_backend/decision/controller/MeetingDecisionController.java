package standnote_backend.decision.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.decision.dto.MeetingDecisionResponseDto;
import standnote_backend.decision.dto.UpdateDecisionRequestDto;
import standnote_backend.decision.service.MeetingDecisionService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class MeetingDecisionController {

    private final MeetingDecisionService decisionService;

    @GetMapping("/meetings/{meetingId}/decisions")
    public ResponseEntity<List<MeetingDecisionResponseDto>> listDecisions(
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        List<MeetingDecisionResponseDto> response = decisionService.listDecisions(meetingId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/decisions/{decisionId}")
    public ResponseEntity<MeetingDecisionResponseDto> updateDecision(
            @PathVariable UUID decisionId,
            @Valid @RequestBody UpdateDecisionRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        MeetingDecisionResponseDto response = decisionService.updateDecision(decisionId, currentUserId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/decisions/{decisionId}")
    public ResponseEntity<Void> deleteDecision(
            @PathVariable UUID decisionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        decisionService.deleteDecision(decisionId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}

