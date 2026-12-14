package standnote_backend.processing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.processing.enums.MeetingProcessingStatus;

import java.util.List;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingProcessingStatusResponseDto {

    private UUID meetingId;
    private MeetingProcessingStatus status;
    private String currentStage;
    private List<String> completedStages;
    private List<String> failedStages;
    private boolean retryAvailable;
    private boolean partialReport;
    private String lastErrorMessage;
}
