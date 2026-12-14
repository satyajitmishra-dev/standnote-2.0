package standnote_backend.actionitem.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.actionitem.entity.ActionExtractionJob;
import standnote_backend.actionitem.enums.ExtractionStatus;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionExtractionJobResponseDto {

    private UUID id;
    private UUID meetingId;
    private ExtractionStatus status;
    private Integer itemsExtracted;
    private Integer decisionsExtracted;
    private Integer questionsExtracted;
    private String errorCode;
    private String errorMessage;
    private Instant startedAt;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public static ActionExtractionJobResponseDto fromEntity(ActionExtractionJob job) {
        if (job == null) return null;

        return ActionExtractionJobResponseDto.builder()
                .id(job.getId())
                .meetingId(job.getMeeting() != null ? job.getMeeting().getId() : null)
                .status(job.getStatus())
                .itemsExtracted(job.getItemsExtracted())
                .decisionsExtracted(job.getDecisionsExtracted())
                .questionsExtracted(job.getQuestionsExtracted())
                .errorCode(job.getErrorCode())
                .errorMessage(job.getErrorMessage())
                .startedAt(job.getStartedAt())
                .completedAt(job.getCompletedAt())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .build();
    }
}

