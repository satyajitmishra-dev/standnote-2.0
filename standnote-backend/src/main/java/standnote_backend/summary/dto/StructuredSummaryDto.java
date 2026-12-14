package standnote_backend.summary.dto;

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
public class StructuredSummaryDto implements Serializable {

    private String executiveSummary;

    @Builder.Default
    private MeetingOverviewDto overview = new MeetingOverviewDto();

    @Builder.Default
    private List<KeyTopicDto> topics = new ArrayList<>();

    @Builder.Default
    private List<DiscussionPointDto> discussionPoints = new ArrayList<>();

    @Builder.Default
    private List<String> highlights = new ArrayList<>();

    @Builder.Default
    private List<MeetingDecisionDto> decisions = new ArrayList<>();

    @Builder.Default
    private List<ImportantQuestionDto> questions = new ArrayList<>();

    @Builder.Default
    private List<String> conclusions = new ArrayList<>();

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MeetingOverviewDto implements Serializable {
        private String purpose;
        @Builder.Default
        private List<String> mainSubjects = new ArrayList<>();
        private String generalOutcome;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KeyTopicDto implements Serializable {
        private String title;
        private String explanation;
        @Builder.Default
        private List<String> discussionDetails = new ArrayList<>();
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DiscussionPointDto implements Serializable {
        private String mainArgument;
        private String importantExplanation;
        private String context;
        private String differingViewpoints;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MeetingDecisionDto implements Serializable {
        private String decision;
        private String context;
        private String timestampReference;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ImportantQuestionDto implements Serializable {
        private String question;
        private String answer;
    }
}

