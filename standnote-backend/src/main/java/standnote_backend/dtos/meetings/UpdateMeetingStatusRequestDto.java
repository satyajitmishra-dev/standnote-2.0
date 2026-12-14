package standnote_backend.dtos.meetings;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.meeting.enums.MeetingStatus;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMeetingStatusRequestDto {

    @NotNull(message = "Meeting status is required")
    private MeetingStatus status;
}

