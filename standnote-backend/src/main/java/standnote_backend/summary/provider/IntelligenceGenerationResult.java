package standnote_backend.summary.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.summary.dto.StructuredSummaryDto;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntelligenceGenerationResult {

    private StructuredSummaryDto structuredContent;
    private String executiveSummary;
    private String summaryText;
    private String modelName;
    private String provider;
    private String promptVersion;
    private Instant generatedAt;
}

