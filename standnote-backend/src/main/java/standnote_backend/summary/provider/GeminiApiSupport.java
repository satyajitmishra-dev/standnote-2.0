package standnote_backend.summary.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import standnote_backend.summary.config.SummaryProperties;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Shared resilient HTTP helper for invoking Google Gemini generateContent endpoints
 * with bounded transient retries and configurable model fallback.
 */
@Slf4j
public final class GeminiApiSupport {

    public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private static final long PRIMARY_RETRY_BASE_MS = 1500L;
    private static final long FALLBACK_SWITCH_DELAY_MS = 350L;

    private GeminiApiSupport() {}

    public record GenerateContentResult(String rawBody, String modelUsed) {}

    public static RestClient buildApiClient(SummaryProperties properties, int minTimeoutSeconds) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        int timeoutMillis = Math.max(minTimeoutSeconds, properties.getTimeoutSeconds()) * 1000;
        requestFactory.setConnectTimeout(timeoutMillis);
        requestFactory.setReadTimeout(timeoutMillis);
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    public static String resolvePrimaryModel(SummaryProperties properties) {
        if (properties != null && properties.getModel() != null && !properties.getModel().isBlank()) {
            return properties.getModel().trim();
        }
        return DEFAULT_MODEL;
    }

    public static List<String> resolveModelCandidates(SummaryProperties properties) {
        Set<String> ordered = new LinkedHashSet<>();
        ordered.add(resolvePrimaryModel(properties));

        String rawFallbacks = properties != null ? properties.getFallbackModels() : null;
        if (rawFallbacks != null && !rawFallbacks.isBlank()) {
            for (String token : rawFallbacks.split(",")) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty()) {
                    ordered.add(trimmed);
                }
            }
        }
        return new ArrayList<>(ordered);
    }

    /**
     * Calls Gemini {@code /models/{model}:generateContent} across the primary model (with one quick
     * jittered retry on transient upstream errors) and optional fallback models if the primary stays
     * overloaded (503/5xx/429) or unavailable (404).
     */
    public static GenerateContentResult generateContentWithRetry(
            RestClient restClient,
            SummaryProperties properties,
            String apiKey,
            Object requestBody,
            String operationLabel
    ) {
        List<String> candidates = resolveModelCandidates(properties);
        RuntimeException primaryFailure = null;

        for (int i = 0; i < candidates.size(); i++) {
            String model = candidates.get(i);
            String endpoint = String.format("/models/%s:generateContent", model);
            int maxAttempts = (i == 0) ? 2 : 1;

            if (i > 0) {
                log.warn("Switching Gemini {} to fallback model={} after primary failure on model={}",
                        operationLabel, model, candidates.get(0));
                sleepQuietly(FALLBACK_SWITCH_DELAY_MS, 250L, primaryFailure);
            }

            for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                try {
                    if (i == 0 && attempt == 1) {
                        log.info("Dispatching Gemini {} request to model={}", operationLabel, model);
                    }
                    String rawBody = restClient.post()
                            .uri(endpoint)
                            .header("x-goog-api-key", apiKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(requestBody)
                            .retrieve()
                            .body(String.class);
                    return new GenerateContentResult(rawBody, model);
                } catch (HttpClientErrorException ex) {
                    int code = ex.getStatusCode().value();
                    boolean hardQuota = (code == 429 && isZeroQuotaError(ex.getResponseBodyAsString()));
                    boolean permanentClientError = (code == 400 || code == 401 || code == 403 || hardQuota);
                    if (permanentClientError) {
                        throw (i > 0 && primaryFailure != null) ? primaryFailure : ex;
                    }

                    if (i == 0 && primaryFailure == null) {
                        primaryFailure = ex;
                    }
                    log.warn("Gemini {} client/rate error on model={} (status={}, attempt={}/{}): {}",
                            operationLabel, model, code, attempt, maxAttempts, ex.getStatusText());

                    if (code == 404) {
                        break;
                    }
                    if (attempt < maxAttempts) {
                        sleepQuietly(PRIMARY_RETRY_BASE_MS, 400L, primaryFailure);
                    }
                } catch (HttpServerErrorException ex) {
                    if (i == 0 && primaryFailure == null) {
                        primaryFailure = ex;
                    }
                    log.warn("Gemini {} server error on model={} (status={}, attempt={}/{}): {}",
                            operationLabel, model, ex.getStatusCode(), attempt, maxAttempts, ex.getStatusText());
                    if (attempt < maxAttempts) {
                        sleepQuietly(PRIMARY_RETRY_BASE_MS, 400L, primaryFailure);
                    }
                } catch (ResourceAccessException ex) {
                    if (i == 0 && primaryFailure == null) {
                        primaryFailure = ex;
                    }
                    log.warn("Gemini {} network/timeout error on model={} (attempt={}/{}): {}",
                            operationLabel, model, attempt, maxAttempts, ex.getMessage());
                    if (attempt < maxAttempts) {
                        sleepQuietly(PRIMARY_RETRY_BASE_MS, 400L, primaryFailure);
                    }
                }
            }
        }

        if (primaryFailure != null) {
            throw primaryFailure;
        }
        throw new ResourceAccessException("Gemini API request failed with no response");
    }

    public static boolean isZeroQuotaError(String responseBody) {
        return responseBody != null
                && responseBody.contains("RESOURCE_EXHAUSTED")
                && responseBody.contains("limit: 0");
    }

    public static String extractCandidateText(JsonNode rootNode) {
        if (rootNode == null) {
            return "";
        }
        return rootNode.path("candidates")
                .path(0)
                .path("content")
                .path("parts")
                .path(0)
                .path("text")
                .asText("");
    }

    public static String stripMarkdownFences(String rawText) {
        if (rawText == null) {
            return "";
        }
        String clean = rawText.trim();
        if (clean.startsWith("```json")) {
            clean = clean.substring(7);
        } else if (clean.startsWith("```")) {
            clean = clean.substring(3);
        }
        if (clean.endsWith("```")) {
            clean = clean.substring(0, clean.length() - 3);
        }
        return clean.trim();
    }

    private static void sleepQuietly(long baseMs, long jitterBoundMs, RuntimeException fallbackException) {
        long delayMs = baseMs + ThreadLocalRandom.current().nextLong(Math.max(1L, jitterBoundMs));
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            if (fallbackException != null) {
                throw fallbackException;
            }
            throw new ResourceAccessException("Interrupted while retrying Gemini API request", new IOException(ie));
        }
    }
}
