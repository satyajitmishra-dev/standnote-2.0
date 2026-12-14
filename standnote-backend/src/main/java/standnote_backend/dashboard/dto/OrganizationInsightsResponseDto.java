package standnote_backend.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationInsightsResponseDto {
    private long totalMeetings;
    private long completedMeetings;
    private double meetingCompletionRate;
    private long totalActionItems;
    private long completedActionItems;
    private long pendingActionItemCount;
    private double actionItemCompletionRate;
    private long averageMeetingDurationSeconds;
    private long totalTranscriptions;
    private long completedTranscriptions;
    private double transcriptionCompletionRate;
    private double summaryGenerationRate;
    private String busiestDayOfWeek;
    private Integer peakMeetingHour;
}
