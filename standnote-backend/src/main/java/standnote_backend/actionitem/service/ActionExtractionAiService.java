package standnote_backend.actionitem.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import standnote_backend.actionitem.dto.ExtractedOutcomesDto;
import standnote_backend.actionitem.prompt.ActionExtractionPromptBuilder;
import standnote_backend.summary.config.SummaryProperties;
import standnote_backend.summary.exception.SummaryException;
import standnote_backend.summary.provider.GeminiApiSupport;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ActionExtractionAiService {

    private final SummaryProperties properties;
    private final ActionExtractionPromptBuilder promptBuilder;
    private final RestClient restClient;
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public ActionExtractionAiService(SummaryProperties properties, ActionExtractionPromptBuilder promptBuilder) {
        this.properties = properties;
        this.promptBuilder = promptBuilder;
        this.restClient = GeminiApiSupport.buildApiClient(properties, 10);
    }

    public ExtractedOutcomesDto extractOutcomes(String meetingTitle, String transcriptText, String executiveSummary) throws Exception {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.info("Gemini API key not configured. Generating realistic mock extracted action items, decisions, and questions.");
            return generateMockOutcomes(meetingTitle);
        }

        String systemInstruction = promptBuilder.buildSystemInstruction();
        String userPrompt = promptBuilder.buildUserPrompt(meetingTitle, transcriptText, executiveSummary);

        Map<String, Object> textPart = Map.of("text", systemInstruction + "\n\n" + userPrompt);
        Map<String, Object> contentObj = Map.of("parts", List.of(textPart));

        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("responseMimeType", "application/json");
        generationConfig.put("temperature", 0.1); // Low temperature for high factual accuracy

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(contentObj),
                "generationConfig", generationConfig
        );

        String rawResponseBody;
        try {
            rawResponseBody = GeminiApiSupport.generateContentWithRetry(
                    restClient, properties, apiKey, requestBody, "outcome-extraction").rawBody();
        } catch (HttpClientErrorException.TooManyRequests ex) {
            log.warn("Gemini API rate limit exceeded during action extraction");
            throw new SummaryException(HttpStatus.TOO_MANY_REQUESTS, "GEMINI_RATE_LIMIT", "AI Provider rate limit reached. Please try again later.", ex);
        } catch (HttpClientErrorException ex) {
            log.error("Gemini API client error during action extraction: status={}", ex.getStatusCode());
            if (ex.getStatusCode().value() == 404) {
                throw new SummaryException(HttpStatus.NOT_FOUND, "GEMINI_MODEL_NOT_FOUND", "Configured AI model is unavailable. Please update GEMINI_MODEL.", ex);
            }
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "GEMINI_CLIENT_ERROR", "AI Provider rejected extraction request: " + ex.getStatusText(), ex);
        } catch (HttpServerErrorException ex) {
            log.error("Gemini API server error during action extraction: status={}", ex.getStatusCode());
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "GEMINI_UPSTREAM_ERROR", "AI Provider server error occurred.", ex);
        } catch (ResourceAccessException ex) {
            log.error("Gemini API timeout during action extraction: {}", ex.getMessage());
            throw new SummaryException(HttpStatus.GATEWAY_TIMEOUT, "GEMINI_TIMEOUT", "AI Provider request timed out.", ex);
        } catch (Exception ex) {
            log.error("Failed to invoke Gemini for action item extraction: {}", ex.getMessage());
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "GEMINI_EXTRACTION_ERROR", "Failed to extract outcomes from AI provider: " + ex.getMessage(), ex);
        }

        if (rawResponseBody == null || rawResponseBody.isBlank()) {
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "EMPTY_AI_RESPONSE", "Received empty response from AI Provider");
        }

        JsonNode rootNode = objectMapper.readTree(rawResponseBody);
        JsonNode parts = rootNode.path("candidates").path(0).path("content").path("parts");
        if (parts.isMissingNode() || !parts.isArray() || parts.isEmpty()) {
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "NO_AI_PARTS", "AI Provider returned empty candidate parts");
        }

        String jsonText = GeminiApiSupport.stripMarkdownFences(GeminiApiSupport.extractCandidateText(rootNode));

        try {
            return objectMapper.readValue(jsonText, ExtractedOutcomesDto.class);
        } catch (Exception ex) {
            log.error("Failed to parse structured JSON from action extraction: {}", ex.getMessage());
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "MALFORMED_AI_JSON", "AI Provider produced malformed outcome JSON: " + ex.getMessage(), ex);
        }
    }

    private ExtractedOutcomesDto generateMockOutcomes(String meetingTitle) {
        return ExtractedOutcomesDto.builder()
                .actionItems(List.of(
                        ExtractedOutcomesDto.ExtractedActionItemDto.builder()
                                .title("Verify Flyway migration scripts for multi-tenant isolation")
                                .description("Validate that foreign keys and schema indexes are applied to Supabase PostgreSQL.")
                                .assigneeName("Alice Engineer")
                                .dueDate("2026-11-10")
                                .priority("HIGH")
                                .sourceText("Alice will verify the database migration scripts by next Tuesday.")
                                .sequenceNumber(1)
                                .confidenceScore(0.95)
                                .build(),
                        ExtractedOutcomesDto.ExtractedActionItemDto.builder()
                                .title("Set up task execution timeout alerting")
                                .description("Configure Actuator monitoring alerts for asynchronous thread pool executors.")
                                .assigneeName("DevOps Team")
                                .dueDate("2026-11-15")
                                .priority("MEDIUM")
                                .sourceText("We should have monitoring alerts configured for thread pools before release.")
                                .sequenceNumber(2)
                                .confidenceScore(0.88)
                                .build()
                ))
                .decisions(List.of(
                        ExtractedOutcomesDto.ExtractedDecisionDto.builder()
                                .title("Store extracted items in dedicated relational tables")
                                .description("The team agreed to normalize action items, decisions, and questions into individual relational tables for query efficiency.")
                                .sourceText("Let's store the action items and decisions in dedicated relational tables.")
                                .sequenceNumber(1)
                                .confidenceScore(0.92)
                                .build()
                ))
                .openQuestions(List.of(
                        ExtractedOutcomesDto.ExtractedQuestionDto.builder()
                                .question("Should manual edits to action items be preserved during AI regeneration?")
                                .context("Discussion on how to handle user changes when re-extracting tasks.")
                                .sourceText("What happens to manually edited action items if we re-run extraction?")
                                .sequenceNumber(3)
                                .build()
                ))
                .build();
    }
}

