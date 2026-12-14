package standnote_backend.transcription.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.transcription.entity.TranscriptSegment;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TranscriptSegmentResponseDto {

    private UUID id;
    private UUID transcriptionId;
    private Integer sequenceNumber;
    private Double startTimeSeconds;
    private Double endTimeSeconds;
    private String text;

    public static TranscriptSegmentResponseDto fromEntity(TranscriptSegment segment) {
        return TranscriptSegmentResponseDto.builder()
                .id(segment.getId())
                .transcriptionId(segment.getTranscription() != null ? segment.getTranscription().getId() : null)
                .sequenceNumber(segment.getSequenceNumber())
                .startTimeSeconds(segment.getStartTimeSeconds())
                .endTimeSeconds(segment.getEndTimeSeconds())
                .text(segment.getText())
                .build();
    }
}

