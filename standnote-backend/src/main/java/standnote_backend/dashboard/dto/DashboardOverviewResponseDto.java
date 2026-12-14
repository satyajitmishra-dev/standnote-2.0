package standnote_backend.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewResponseDto {
    private long totalMeetings;
    private long completedMeetings;
    private long scheduledMeetings;
    private long totalRecordings;
    private long completedTranscriptions;
    private long generatedSummaries;
    private long totalActionItems;
    private long pendingActionItems;
    private long completedActionItems;
    private long totalMeetingDurationSeconds;
}
