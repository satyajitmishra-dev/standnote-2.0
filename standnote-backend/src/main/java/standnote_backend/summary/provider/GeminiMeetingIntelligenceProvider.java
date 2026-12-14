package standnote_backend.summary.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import standnote_backend.summary.config.SummaryProperties;
import standnote_backend.summary.dto.StructuredSummaryDto;
import standnote_backend.summary.exception.SummaryException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class GeminiMeetingIntelligenceProvider implements MeetingIntelligenceProvider {

    private final SummaryProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GeminiMeetingIntelligenceProvider(SummaryProperties properties) {
        this.properties = properties;
        this.objectMapper = JsonMapper.builder().build();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        int timeoutMillis = Math.max(10, properties.getTimeoutSeconds()) * 1000;
        requestFactory.setConnectTimeout(timeoutMillis);
        requestFactory.setReadTimeout(timeoutMillis);

        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public IntelligenceGenerationResult generateSummary(String prompt, String systemInstruction, String language) throws Exception {
        String model = properties.getModel() != null ? properties.getModel() : "gemini-2.5-flash";
        String endpoint = String.format("/models/%s:generateContent", model);

        log.info("Dispatching request to Gemini API model={}", model);

        // Assemble Gemini payload with JSON mode
        Map<String, Object> textPart = Map.of("text", (systemInstruction != null ? systemInstruction + "\n\n" : "") + prompt);
        Map<String, Object> contentObj = Map.of("parts", List.of(textPart));

        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("responseMimeType", "application/json");
        generationConfig.put("temperature", properties.getTemperature());

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(contentObj),
                "generationConfig", generationConfig
        );

        String rawResponseBody;
        try {
            rawResponseBody = restClient.post()
                    .uri(endpoint)
                    .header("x-goog-api-key", properties.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
        } catch (HttpClientErrorException.TooManyRequests ex) {
            log.warn("Gemini API rate limit exceeded: status={}", ex.getStatusCode());
            throw new SummaryException(HttpStatus.TOO_MANY_REQUESTS, "GEMINI_RATE_LIMIT", "AI Provider rate limit reached. Please try again later.", ex);
        } catch (HttpClientErrorException ex) {
            log.error("Gemini API client error: status={}", ex.getStatusCode());
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "GEMINI_CLIENT_ERROR", "AI Provider rejected request: " + ex.getStatusText(), ex);
        } catch (HttpServerErrorException ex) {
            log.error("Gemini API server error: status={}", ex.getStatusCode());
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "GEMINI_UPSTREAM_ERROR", "AI Provider server error occurred.", ex);
        } catch (ResourceAccessException ex) {
            log.error("Gemini API network timeout/failure: {}", ex.getMessage());
            throw new SummaryException(HttpStatus.GATEWAY_TIMEOUT, "GEMINI_TIMEOUT", "AI Provider request timed out.", ex);
        } catch (Exception ex) {
            log.error("Unexpected error invoking Gemini API: {}", ex.getMessage());
            throw new SummaryException(HttpStatus.INTERNAL_SERVER_ERROR, "GEMINI_INVOCATION_ERROR", "Failed to communicate with AI Provider.", ex);
        }

        if (rawResponseBody == null || rawResponseBody.isBlank()) {
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "EMPTY_AI_RESPONSE", "Received empty response from AI Provider");
        }

        JsonNode rootNode = objectMapper.readTree(rawResponseBody);
        JsonNode candidates = rootNode.path("candidates");
        if (candidates.isMissingNode() || !candidates.isArray() || candidates.isEmpty()) {
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "NO_AI_CANDIDATE", "AI Provider returned no candidate content");
        }

        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (parts.isMissingNode() || !parts.isArray() || parts.isEmpty()) {
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "NO_AI_PARTS", "AI Provider returned empty candidate parts");
        }

        String jsonText = parts.get(0).path("text").asText("");
        if (jsonText.isBlank()) {
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "EMPTY_AI_TEXT", "AI Provider content part is empty");
        }

        // Clean any accidental markdown fence if present
        String cleanJson = jsonText.trim();
        if (cleanJson.startsWith("```json")) {
            cleanJson = cleanJson.substring(7);
        } else if (cleanJson.startsWith("```")) {
            cleanJson = cleanJson.substring(3);
        }
        if (cleanJson.endsWith("```")) {
            cleanJson = cleanJson.substring(0, cleanJson.length() - 3);
        }
        cleanJson = cleanJson.trim();

        StructuredSummaryDto structuredDto;
        try {
            structuredDto = objectMapper.readValue(cleanJson, StructuredSummaryDto.class);
        } catch (Exception ex) {
            log.error("Failed to parse structured JSON from Gemini output: {}", ex.getMessage());
            throw new SummaryException(HttpStatus.BAD_GATEWAY, "MALFORMED_AI_JSON", "AI Provider produced invalid structured JSON output: " + ex.getMessage(), ex);
        }

        String executiveSummary = structuredDto.getExecutiveSummary() != null ? structuredDto.getExecutiveSummary().trim() : "";
        String summaryText = renderMarkdownSummary(structuredDto);

        return IntelligenceGenerationResult.builder()
                .structuredContent(structuredDto)
                .executiveSummary(executiveSummary)
                .summaryText(summaryText)
                .modelName(model)
                .provider(getProviderName())
                .promptVersion("v1.0")
                .generatedAt(Instant.now())
                .build();
    }

    @Override
    public String getProviderName() {
        return "GEMINI";
    }

    @Override
    public String getModelName() {
        return properties.getModel() != null ? properties.getModel() : "gemini-2.5-flash";
    }

    public static String renderMarkdownSummary(StructuredSummaryDto dto) {
        StringBuilder sb = new StringBuilder();

        if (dto.getExecutiveSummary() != null && !dto.getExecutiveSummary().isBlank()) {
            sb.append("## Executive Summary\n\n")
              .append(dto.getExecutiveSummary().trim())
              .append("\n\n");
        }

        if (dto.getOverview() != null) {
            sb.append("## Meeting Overview\n\n");
            if (dto.getOverview().getPurpose() != null && !dto.getOverview().getPurpose().isBlank()) {
                sb.append("**Purpose:** ").append(dto.getOverview().getPurpose().trim()).append("\n\n");
            }
            if (dto.getOverview().getMainSubjects() != null && !dto.getOverview().getMainSubjects().isEmpty()) {
                sb.append("**Main Subjects:**\n");
                for (String subj : dto.getOverview().getMainSubjects()) {
                    sb.append("- ").append(subj).append("\n");
                }
                sb.append("\n");
            }
            if (dto.getOverview().getGeneralOutcome() != null && !dto.getOverview().getGeneralOutcome().isBlank()) {
                sb.append("**General Outcome:** ").append(dto.getOverview().getGeneralOutcome().trim()).append("\n\n");
            }
        }

        if (dto.getTopics() != null && !dto.getTopics().isEmpty()) {
            sb.append("## Key Topics\n\n");
            for (StructuredSummaryDto.KeyTopicDto topic : dto.getTopics()) {
                sb.append("### ").append(topic.getTitle() != null ? topic.getTitle() : "Topic").append("\n");
                if (topic.getExplanation() != null && !topic.getExplanation().isBlank()) {
                    sb.append(topic.getExplanation().trim()).append("\n\n");
                }
                if (topic.getDiscussionDetails() != null && !topic.getDiscussionDetails().isEmpty()) {
                    for (String detail : topic.getDiscussionDetails()) {
                        sb.append("- ").append(detail).append("\n");
                    }
                    sb.append("\n");
                }
            }
        }

        if (dto.getDiscussionPoints() != null && !dto.getDiscussionPoints().isEmpty()) {
            sb.append("## Discussion Points\n\n");
            for (StructuredSummaryDto.DiscussionPointDto dp : dto.getDiscussionPoints()) {
                if (dp.getMainArgument() != null && !dp.getMainArgument().isBlank()) {
                    sb.append("- **").append(dp.getMainArgument().trim()).append("**: ");
                } else {
                    sb.append("- ");
                }
                if (dp.getImportantExplanation() != null && !dp.getImportantExplanation().isBlank()) {
                    sb.append(dp.getImportantExplanation().trim()).append(" ");
                }
                if (dp.getContext() != null && !dp.getContext().isBlank()) {
                    sb.append("(Context: ").append(dp.getContext().trim()).append(") ");
                }
                if (dp.getDifferingViewpoints() != null && !dp.getDifferingViewpoints().isBlank()) {
                    sb.append("[Viewpoints: ").append(dp.getDifferingViewpoints().trim()).append("]");
                }
                sb.append("\n");
            }
            sb.append("\n");
        }

        if (dto.getHighlights() != null && !dto.getHighlights().isEmpty()) {
            sb.append("## Key Highlights\n\n");
            for (String highlight : dto.getHighlights()) {
                sb.append("- ").append(highlight).append("\n");
            }
            sb.append("\n");
        }

        if (dto.getDecisions() != null && !dto.getDecisions().isEmpty()) {
            sb.append("## Decisions\n\n");
            for (StructuredSummaryDto.MeetingDecisionDto dec : dto.getDecisions()) {
                sb.append("- **Decision:** ").append(dec.getDecision() != null ? dec.getDecision().trim() : "").append("\n");
                if (dec.getContext() != null && !dec.getContext().isBlank()) {
                    sb.append("  - *Context:* ").append(dec.getContext().trim()).append("\n");
                }
                if (dec.getTimestampReference() != null && !dec.getTimestampReference().isBlank()) {
                    sb.append("  - *Reference:* ").append(dec.getTimestampReference().trim()).append("\n");
                }
            }
            sb.append("\n");
        }

        if (dto.getQuestions() != null && !dto.getQuestions().isEmpty()) {
            sb.append("## Important Questions\n\n");
            for (StructuredSummaryDto.ImportantQuestionDto q : dto.getQuestions()) {
                sb.append("- **Q:** ").append(q.getQuestion() != null ? q.getQuestion().trim() : "").append("\n");
                if (q.getAnswer() != null && !q.getAnswer().isBlank()) {
                    sb.append("  - **A:** ").append(q.getAnswer().trim()).append("\n");
                }
            }
            sb.append("\n");
        }

        if (dto.getConclusions() != null && !dto.getConclusions().isEmpty()) {
            sb.append("## Conclusions\n\n");
            for (String conclusion : dto.getConclusions()) {
                sb.append("- ").append(conclusion).append("\n");
            }
            sb.append("\n");
        }

        return sb.toString().trim();
    }
}
