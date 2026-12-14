package standnote_backend.openquestion.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.actionitem.enums.QuestionStatus;
import standnote_backend.openquestion.dto.OpenQuestionResponseDto;
import standnote_backend.openquestion.service.OpenQuestionService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class OpenQuestionController {

    private final OpenQuestionService questionService;

    @GetMapping("/meetings/{meetingId}/open-questions")
    public ResponseEntity<List<OpenQuestionResponseDto>> listQuestions(
            @PathVariable UUID meetingId,
            @RequestParam(required = false) QuestionStatus status,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        List<OpenQuestionResponseDto> response = questionService.listQuestions(meetingId, currentUserId, status);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/open-questions/{questionId}/resolve")
    public ResponseEntity<OpenQuestionResponseDto> resolveQuestion(
            @PathVariable UUID questionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        OpenQuestionResponseDto response = questionService.resolveQuestion(questionId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/open-questions/{questionId}")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable UUID questionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        questionService.deleteQuestion(questionId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}

