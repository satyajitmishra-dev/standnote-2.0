package standnote_backend.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpcomingMeetingResponseDto {
    private UUID meetingId;
    private String title;
    private MeetingPlatform platform;
    private MeetingStatus status;
    private Instant scheduledAt;
    private String description;
    private UUID createdById;
    private String createdByName;
}
