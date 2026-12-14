package standnote_backend.transcription.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TranscriptionResponseDto {

    private UUID id;
    private UUID recordingSessionId;
    private TranscriptionStatus status;
    private String provider;
    private String model;
    private String language;
    private String transcriptText;
    private Long durationSeconds;
    private String errorCode;
    private String errorMessage;
    private Instant startedAt;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public static TranscriptionResponseDto fromEntity(Transcription transcription) {
        return TranscriptionResponseDto.builder()
                .id(transcription.getId())
                .recordingSessionId(transcription.getRecordingSession() != null ? transcription.getRecordingSession().getId() : null)
                .status(transcription.getStatus())
                .provider(transcription.getProvider())
                .model(transcription.getModel())
                .language(transcription.getLanguage())
                .transcriptText(transcription.getTranscriptText())
                .durationSeconds(transcription.getDurationSeconds())
                .errorCode(transcription.getErrorCode())
                .errorMessage(transcription.getErrorMessage())
                .startedAt(transcription.getStartedAt())
                .completedAt(transcription.getCompletedAt())
                .createdAt(transcription.getCreatedAt())
                .updatedAt(transcription.getUpdatedAt())
                .build();
    }
}

