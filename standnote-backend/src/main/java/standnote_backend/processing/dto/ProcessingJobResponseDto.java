package standnote_backend.processing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.processing.enums.ProcessingJobStatus;
import standnote_backend.processing.enums.ProcessingJobType;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessingJobResponseDto {

    private UUID id;
    private UUID meetingId;
    private UUID recordingSessionId;
    private ProcessingJobType jobType;
    private ProcessingJobStatus status;
    private int attemptCount;
    private int maxAttempts;
    private Instant availableAt;
    private Instant startedAt;
    private Instant completedAt;
    private String lastErrorCode;
    private String lastErrorMessage;
    private Instant createdAt;
    private Instant updatedAt;

    public static ProcessingJobResponseDto from(ProcessingJob job) {
        return ProcessingJobResponseDto.builder()
                .id(job.getId())
                .meetingId(job.getMeeting() != null ? job.getMeeting().getId() : null)
                .recordingSessionId(job.getRecordingSession() != null ? job.getRecordingSession().getId() : null)
                .jobType(job.getJobType())
                .status(job.getStatus())
                .attemptCount(job.getAttemptCount())
                .maxAttempts(job.getMaxAttempts())
                .availableAt(job.getAvailableAt())
                .startedAt(job.getStartedAt())
                .completedAt(job.getCompletedAt())
                .lastErrorCode(job.getLastErrorCode())
                .lastErrorMessage(job.getLastErrorMessage())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .build();
    }
}
