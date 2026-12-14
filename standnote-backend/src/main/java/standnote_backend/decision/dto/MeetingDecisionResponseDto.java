package standnote_backend.decision.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.decision.entity.MeetingDecision;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingDecisionResponseDto {

    private UUID id;
    private UUID meetingId;
    private UUID organizationId;
    private String title;
    private String description;
    private UUID sourceTranscriptSegmentId;
    private String sourceText;
    private BigDecimal confidenceScore;
    private Instant createdAt;
    private Instant updatedAt;

    public static MeetingDecisionResponseDto fromEntity(MeetingDecision decision) {
        if (decision == null) return null;

        return MeetingDecisionResponseDto.builder()
                .id(decision.getId())
                .meetingId(decision.getMeeting() != null ? decision.getMeeting().getId() : null)
                .organizationId(decision.getOrganization() != null ? decision.getOrganization().getId() : null)
                .title(decision.getTitle())
                .description(decision.getDescription())
                .sourceTranscriptSegmentId(decision.getSourceTranscriptSegment() != null ? decision.getSourceTranscriptSegment().getId() : null)
                .sourceText(decision.getSourceText())
                .confidenceScore(decision.getConfidenceScore())
                .createdAt(decision.getCreatedAt())
                .updatedAt(decision.getUpdatedAt())
                .build();
    }
}

