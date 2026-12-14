package standnote_backend.actionitem.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExtractedOutcomesDto implements Serializable {

    @Builder.Default
    private List<ExtractedActionItemDto> actionItems = new ArrayList<>();

    @Builder.Default
    private List<ExtractedDecisionDto> decisions = new ArrayList<>();

    @Builder.Default
    private List<ExtractedQuestionDto> openQuestions = new ArrayList<>();

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExtractedActionItemDto implements Serializable {
        private String title;
        private String description;
        private String assigneeName;
        private String dueDate;
        private String priority;
        private String sourceText;
        private Integer sequenceNumber;
        private Double confidenceScore;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExtractedDecisionDto implements Serializable {
        private String title;
        private String description;
        private String sourceText;
        private Integer sequenceNumber;
        private Double confidenceScore;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExtractedQuestionDto implements Serializable {
        private String question;
        private String context;
        private String sourceText;
        private Integer sequenceNumber;
    }
}

