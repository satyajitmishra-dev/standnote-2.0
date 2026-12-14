package standnote_backend.actionitem.controller;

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
import standnote_backend.actionitem.dto.ActionExtractionJobResponseDto;
import standnote_backend.actionitem.dto.ActionItemResponseDto;
import standnote_backend.actionitem.dto.UpdateActionItemRequestDto;
import standnote_backend.actionitem.dto.UpdateActionItemStatusRequestDto;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;
import standnote_backend.actionitem.service.ActionItemService;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ActionItemController {

    private final ActionItemService actionItemService;

    @PostMapping("/meetings/{meetingId}/action-items/extract")
    public ResponseEntity<ActionExtractionJobResponseDto> triggerExtraction(
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        ActionExtractionJobResponseDto response = actionItemService.triggerExtraction(meetingId, currentUserId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/meetings/{meetingId}/action-items")
    public ResponseEntity<Page<ActionItemResponseDto>> listActionItems(
            @PathVariable UUID meetingId,
            @RequestParam(required = false) ActionItemStatus status,
            @RequestParam(required = false) ActionPriority priority,
            @RequestParam(required = false) UUID assigneeUserId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueBefore,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueAfter,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<ActionItemResponseDto> response = actionItemService.listActionItems(
                meetingId, currentUserId, status, priority, assigneeUserId, dueBefore, dueAfter, pageable);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/action-items/{actionItemId}")
    public ResponseEntity<ActionItemResponseDto> updateActionItem(
            @PathVariable UUID actionItemId,
            @Valid @RequestBody UpdateActionItemRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        ActionItemResponseDto response = actionItemService.updateActionItem(actionItemId, currentUserId, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/action-items/{actionItemId}/status")
    public ResponseEntity<ActionItemResponseDto> updateActionItemStatus(
            @PathVariable UUID actionItemId,
            @Valid @RequestBody UpdateActionItemStatusRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        ActionItemResponseDto response = actionItemService.updateActionItemStatus(actionItemId, currentUserId, request.getStatus());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/action-items/{actionItemId}")
    public ResponseEntity<Void> deleteActionItem(
            @PathVariable UUID actionItemId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        actionItemService.deleteActionItem(actionItemId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}

