package standnote_backend.actionitem.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.actionitem.enums.ActionPriority;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateActionItemRequestDto {

    @Size(min = 1, max = 255, message = "Title must be between 1 and 255 characters")
    private String title;

    private String description;

    private UUID assigneeUserId;

    @Size(max = 100, message = "Assignee name must not exceed 100 characters")
    private String assigneeName;

    private LocalDate dueDate;

    private ActionPriority priority;
}

