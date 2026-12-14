package standnote_backend.actionitem.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.actionitem.enums.ActionItemStatus;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateActionItemStatusRequestDto {

    @NotNull(message = "Status is required")
    private ActionItemStatus status;
}

