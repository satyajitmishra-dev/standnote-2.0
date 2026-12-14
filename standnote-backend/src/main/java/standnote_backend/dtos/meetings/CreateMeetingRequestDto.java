package standnote_backend.dtos.meetings;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.meeting.enums.MeetingPlatform;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateMeetingRequestDto {

    @NotBlank(message = "Meeting title is required")
    @Size(max = 255, message = "Meeting title must not exceed 255 characters")
    private String title;

    @Size(max = 5000, message = "Description must not exceed 5000 characters")
    private String description;

    @Size(max = 1000, message = "Meeting URL must not exceed 1000 characters")
    @Pattern(regexp = "^(https?://).*", message = "Meeting URL must start with http:// or https://")
    private String meetingUrl;

    @NotNull(message = "Platform is required")
    private MeetingPlatform platform;

    private Instant scheduledAt;
}

