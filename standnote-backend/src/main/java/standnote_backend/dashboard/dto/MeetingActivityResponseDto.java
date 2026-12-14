package standnote_backend.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingActivityResponseDto {
    private String period;
    private long meetingCount;
    private long completedMeetingCount;
    private long recordingCount;
    private long totalDurationSeconds;
}
