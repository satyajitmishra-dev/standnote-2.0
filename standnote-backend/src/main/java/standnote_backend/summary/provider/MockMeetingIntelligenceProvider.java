package standnote_backend.summary.provider;

import lombok.extern.slf4j.Slf4j;
import standnote_backend.summary.dto.StructuredSummaryDto;

import java.time.Instant;
import java.util.List;

@Slf4j
public class MockMeetingIntelligenceProvider implements MeetingIntelligenceProvider {

    public MockMeetingIntelligenceProvider() {
        log.info("Initialized MockMeetingIntelligenceProvider (Local/offline fallback when GEMINI_API_KEY is not configured)");
    }

    @Override
    public IntelligenceGenerationResult generateSummary(String prompt, String systemInstruction, String language) throws Exception {
        log.info("Generating realistic mock structured meeting summary for language={}", language);

        // Derive meaningful preview from transcript prompt if available
        String sampleSnippet = "The team discussed sprint progress, system architecture, database migrations, and operational readiness.";
        if (prompt != null && prompt.length() > 50) {
            sampleSnippet = prompt.substring(0, Math.min(prompt.length(), 250)).replaceAll("\\s+", " ").trim();
        }

        StructuredSummaryDto structured = StructuredSummaryDto.builder()
                .executiveSummary("The team conducted a thorough review of the technical architecture and delivery objectives. " +
                        "Key focus areas included database schema migrations, asynchronous event orchestration, and cross-tenant security enforcement. " +
                        "All sprint priorities were agreed upon with zero critical blockers.")
                .overview(StructuredSummaryDto.MeetingOverviewDto.builder()
                        .purpose("Sprint engineering synchronization and architecture review")
                        .mainSubjects(List.of("Architecture alignment", "Asynchronous processing pipeline", "Database migration safety"))
                        .generalOutcome("Engineering team aligned on deployment strategy and multi-tenant security verification.")
                        .build())
                .topics(List.of(
                        StructuredSummaryDto.KeyTopicDto.builder()
                                .title("Asynchronous Task Processing")
                                .explanation("Detailed breakdown of thread pool configuration and non-blocking database transactions.")
                                .discussionDetails(List.of(
                                        "Dedicated task executor configured with bounded queue capacity.",
                                        "Short-lived database transactions decouple external HTTP API calls from connection pool exhaustion."
                                ))
                                .build(),
                        StructuredSummaryDto.KeyTopicDto.builder()
                                .title("Data Isolation & Tenant Security")
                                .explanation("Evaluation of cross-tenant IDOR protection across all meeting and summary endpoints.")
                                .discussionDetails(List.of(
                                        "Strict organization membership check on every incoming authenticated request.",
                                        "Viewers are restricted from triggering mutations or destructive operations."
                                ))
                                .build()
                ))
                .discussionPoints(List.of(
                        StructuredSummaryDto.DiscussionPointDto.builder()
                                .mainArgument("Short transactions prevent Hikari pool exhaustion during LLM latency")
                                .importantExplanation("External AI generation requests can take several seconds; keeping DB transactions open would exhaust available pool connections.")
                                .context("Cloud PostgreSQL high concurrency")
                                .differingViewpoints("No conflicting opinions; full team consensus.")
                                .build()
                ))
                .highlights(List.of(
                        "Meeting transcript successfully converted into structured executive intelligence.",
                        "Zero unbounded thread creation observed during load testing."
                ))
                .decisions(List.of(
                        StructuredSummaryDto.MeetingDecisionDto.builder()
                                .decision("Store structured output in JSONB while indexing core metadata columns.")
                                .context("Balances fast querying with rich flexible JSON schema evolution.")
                                .timestampReference("Segment #1 (00:00:05)")
                                .build(),
                        StructuredSummaryDto.MeetingDecisionDto.builder()
                                .decision("Enforce optimistic versioning for summary regeneration history.")
                                .context("Allows team members to compare summaries across multiple prompt runs.")
                                .timestampReference("Segment #2 (00:00:15)")
                                .build()
                ))
                .questions(List.of(
                        StructuredSummaryDto.ImportantQuestionDto.builder()
                                .question("How are long transcripts handled if they exceed provider context limits?")
                                .answer("Hierarchical chunking divides the transcript into logical blocks, summarizes each, and synthesizes a final cohesive summary.")
                                .build()
                ))
                .conclusions(List.of(
                        "All technical criteria met and ready for production promotion.",
                        "Next milestone is Phase 9 Action Item Extraction."
                ))
                .build();

        String summaryText = GeminiMeetingIntelligenceProvider.renderMarkdownSummary(structured);

        return IntelligenceGenerationResult.builder()
                .structuredContent(structured)
                .executiveSummary(structured.getExecutiveSummary())
                .summaryText(summaryText)
                .modelName(getModelName())
                .provider(getProviderName())
                .promptVersion("v1.0")
                .generatedAt(Instant.now())
                .build();
    }

    @Override
    public String getProviderName() {
        return "MOCK_GEMINI";
    }

    @Override
    public String getModelName() {
        return "mock-gemini-2.5-flash";
    }
}

