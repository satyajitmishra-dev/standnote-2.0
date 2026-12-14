package standnote_backend.openquestion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.actionitem.enums.QuestionStatus;
import standnote_backend.openquestion.entity.OpenQuestion;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenQuestionResponseDto {

    private UUID id;
    private UUID meetingId;
    private UUID organizationId;
    private String question;
    private String context;
    private QuestionStatus status;
    private UUID sourceTranscriptSegmentId;
    private String sourceText;
    private UUID resolvedById;
    private Instant resolvedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public static OpenQuestionResponseDto fromEntity(OpenQuestion q) {
        if (q == null) return null;

        return OpenQuestionResponseDto.builder()
                .id(q.getId())
                .meetingId(q.getMeeting() != null ? q.getMeeting().getId() : null)
                .organizationId(q.getOrganization() != null ? q.getOrganization().getId() : null)
                .question(q.getQuestion())
                .context(q.getContext())
                .status(q.getStatus())
                .sourceTranscriptSegmentId(q.getSourceTranscriptSegment() != null ? q.getSourceTranscriptSegment().getId() : null)
                .sourceText(q.getSourceText())
                .resolvedById(q.getResolvedBy() != null ? q.getResolvedBy().getId() : null)
                .resolvedAt(q.getResolvedAt())
                .createdAt(q.getCreatedAt())
                .updatedAt(q.getUpdatedAt())
                .build();
    }
}

