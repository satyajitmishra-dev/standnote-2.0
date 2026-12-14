package standnote_backend.summary.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.summary.entity.MeetingSummary;
import standnote_backend.summary.enums.SummaryStatus;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingSummaryResponseDto {

    private UUID id;
    private UUID meetingId;
    private UUID transcriptionId;
    private Integer version;
    private Boolean isCurrent;
    private SummaryStatus status;
    private String provider;
    private String modelName;
    private String promptVersion;
    private String language;
    private String executiveSummary;
    private String summaryText;
    private StructuredSummaryDto structuredContent;
    private String errorCode;
    private String errorMessage;
    private Instant generatedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public static MeetingSummaryResponseDto fromEntity(MeetingSummary summary) {
        if (summary == null) {
            return null;
        }

        return MeetingSummaryResponseDto.builder()
                .id(summary.getId())
                .meetingId(summary.getMeeting() != null ? summary.getMeeting().getId() : null)
                .transcriptionId(summary.getTranscription() != null ? summary.getTranscription().getId() : null)
                .version(summary.getVersion())
                .isCurrent(summary.getIsCurrent())
                .status(summary.getStatus())
                .provider(summary.getProvider())
                .modelName(summary.getModelName())
                .promptVersion(summary.getPromptVersion())
                .language(summary.getLanguage())
                .executiveSummary(summary.getExecutiveSummary())
                .summaryText(summary.getSummaryText())
                .structuredContent(summary.getStructuredContent())
                .errorCode(summary.getErrorCode())
                .errorMessage(summary.getErrorMessage())
                .generatedAt(summary.getGeneratedAt())
                .createdAt(summary.getCreatedAt())
                .updatedAt(summary.getUpdatedAt())
                .build();
    }
}

