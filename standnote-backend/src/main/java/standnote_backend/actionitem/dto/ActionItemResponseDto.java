package standnote_backend.actionitem.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.actionitem.entity.ActionItem;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionItemResponseDto {

    private UUID id;
    private UUID meetingId;
    private UUID organizationId;
    private String title;
    private String description;
    private UUID assigneeUserId;
    private String assigneeName;
    private LocalDate dueDate;
    private ActionPriority priority;
    private ActionItemStatus status;
    private UUID sourceTranscriptSegmentId;
    private String sourceText;
    private BigDecimal confidenceScore;
    private Boolean isManuallyEdited;
    private UUID createdById;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public static ActionItemResponseDto fromEntity(ActionItem item) {
        if (item == null) return null;

        return ActionItemResponseDto.builder()
                .id(item.getId())
                .meetingId(item.getMeeting() != null ? item.getMeeting().getId() : null)
                .organizationId(item.getOrganization() != null ? item.getOrganization().getId() : null)
                .title(item.getTitle())
                .description(item.getDescription())
                .assigneeUserId(item.getAssigneeUser() != null ? item.getAssigneeUser().getId() : null)
                .assigneeName(item.getAssigneeName())
                .dueDate(item.getDueDate())
                .priority(item.getPriority())
                .status(item.getStatus())
                .sourceTranscriptSegmentId(item.getSourceTranscriptSegment() != null ? item.getSourceTranscriptSegment().getId() : null)
                .sourceText(item.getSourceText())
                .confidenceScore(item.getConfidenceScore())
                .isManuallyEdited(item.getIsManuallyEdited())
                .createdById(item.getCreatedBy() != null ? item.getCreatedBy().getId() : null)
                .completedAt(item.getCompletedAt())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }
}

