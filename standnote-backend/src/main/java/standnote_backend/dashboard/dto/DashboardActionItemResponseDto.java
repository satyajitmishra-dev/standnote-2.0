package standnote_backend.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import standnote_backend.actionitem.entity.ActionItem;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardActionItemResponseDto {
    private UUID actionItemId;
    private UUID meetingId;
    private String meetingTitle;
    private String title;
    private String description;
    private ActionPriority priority;
    private ActionItemStatus status;
    private UUID assigneeUserId;
    private String assigneeName;
    private LocalDate dueDate;
    private boolean isOverdue;
    private BigDecimal confidenceScore;
    private Instant createdAt;

    public static DashboardActionItemResponseDto fromEntity(ActionItem item) {
        boolean overdue = item.getDueDate() != null
                && item.getDueDate().isBefore(LocalDate.now())
                && item.getStatus() != ActionItemStatus.COMPLETED;

        return DashboardActionItemResponseDto.builder()
                .actionItemId(item.getId())
                .meetingId(item.getMeeting() != null ? item.getMeeting().getId() : null)
                .meetingTitle(item.getMeeting() != null ? item.getMeeting().getTitle() : null)
                .title(item.getTitle())
                .description(item.getDescription())
                .priority(item.getPriority())
                .status(item.getStatus())
                .assigneeUserId(item.getAssigneeUser() != null ? item.getAssigneeUser().getId() : null)
                .assigneeName(item.getAssigneeUser() != null ? item.getAssigneeUser().getFullName() : item.getAssigneeName())
                .dueDate(item.getDueDate())
                .isOverdue(overdue)
                .confidenceScore(item.getConfidenceScore())
                .createdAt(item.getCreatedAt())
                .build();
    }
}
