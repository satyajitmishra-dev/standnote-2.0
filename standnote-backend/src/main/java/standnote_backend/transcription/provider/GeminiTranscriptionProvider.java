package standnote_backend.transcription.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import standnote_backend.summary.config.SummaryProperties;
import standnote_backend.summary.provider.GeminiApiSupport;
import standnote_backend.transcription.exception.TranscriptionException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
public class GeminiTranscriptionProvider implements SpeechToTextProvider {

    private static final int INLINE_MAX_BYTES = 12 * 1024 * 1024;
    private static final int FILE_ACTIVE_MAX_POLLS = 20;
    private static final long FILE_ACTIVE_POLL_DELAY_MS = 1500L;

    private final SummaryProperties properties;
    private final RestClient apiClient;
    private final RestClient rawClient;
    private final ObjectMapper objectMapper;

    public GeminiTranscriptionProvider(SummaryProperties properties) {
        this.properties = properties;
        this.objectMapper = JsonMapper.builder().build();

        this.apiClient = GeminiApiSupport.buildApiClient(properties, 30);
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMs = Math.max(30, properties.getTimeoutSeconds()) * 1000;
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.rawClient = RestClient.builder()
                .requestFactory(factory)
                .build();

        log.info("Initialized Gemini Audio Transcription Provider with model: {}", getModelName());
    }

    @Override
    public TranscriptionResult transcribeAudio(
            InputStream audioStream,
            String fileName,
            String contentType,
            TranscriptionOptions options
    ) {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new TranscriptionException(
                    HttpStatus.UNAUTHORIZED,
                    "GEMINI_AUTH_ERROR",
                    "Gemini API key is not configured"
            );
        }

        String uploadedFileName = null;
        try {
            byte[] audioBytes = audioStream.readAllBytes();
            if (audioBytes.length == 0) {
                throw new TranscriptionException(
                        HttpStatus.BAD_REQUEST,
                        "GEMINI_INVALID_AUDIO",
                        "Uploaded audio stream is empty"
                );
            }

            String mimeType = resolveMimeType(fileName, contentType);
            String prompt = buildTranscriptionPrompt(options);

            Map<String, Object> mediaPart;
            if (audioBytes.length <= INLINE_MAX_BYTES) {
                log.info("Sending inline audio transcription request to Gemini: bytes={}, mimeType={}, model={}",
                        audioBytes.length, mimeType, getModelName());
                mediaPart = Map.of(
                        "inlineData", Map.of(
                                "mimeType", mimeType,
                                "data", Base64.getEncoder().encodeToString(audioBytes)
                        )
                );
            } else {
                log.info("Uploading large audio ({} bytes, mimeType={}) to Gemini Files API for transcription",
                        audioBytes.length, mimeType);
                UploadedGeminiFile uploaded = uploadViaFilesApi(apiKey, audioBytes, mimeType, fileName);
                uploadedFileName = uploaded.name();
                mediaPart = Map.of(
                        "fileData", Map.of(
                                "mimeType", mimeType,
                                "fileUri", uploaded.uri()
                        )
                );
            }

            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("responseMimeType", "application/json");
            generationConfig.put("temperature", 0.0);

            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(mediaPart, Map.of("text", prompt)))
                    ),
                    "generationConfig", generationConfig
            );

            String rawResponse = GeminiApiSupport.generateContentWithRetry(
                    apiClient, properties, apiKey, requestBody, "transcription").rawBody();

            return parseTranscriptionResponse(rawResponse, options);

        } catch (TranscriptionException ex) {
            throw ex;
        } catch (HttpClientErrorException ex) {
            int code = ex.getStatusCode().value();
            String respBody = ex.getResponseBodyAsString();
            log.error("Gemini transcription client error status={}: {}", code, respBody);
            if (code == 401 || code == 403) {
                throw new TranscriptionException(
                        HttpStatus.UNAUTHORIZED,
                        "GEMINI_AUTH_ERROR",
                        "Gemini API key was rejected (HTTP " + code + "). Check GEMINI_API_KEY.",
                        ex
                );
            }
            if (code == 404) {
                throw new TranscriptionException(
                        HttpStatus.NOT_FOUND,
                        "GEMINI_MODEL_NOT_FOUND",
                        "Gemini model '" + getModelName() + "' is unavailable (HTTP 404). Update GEMINI_MODEL.",
                        ex
                );
            }
            if (code == 429) {
                if (GeminiApiSupport.isZeroQuotaError(respBody)) {
                    throw new TranscriptionException(
                            HttpStatus.PAYMENT_REQUIRED,
                            "GEMINI_QUOTA_EXCEEDED",
                            "Gemini API quota exceeded. Please check Gemini API billing/limits.",
                            ex
                    );
                }
                throw new TranscriptionException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "GEMINI_RATE_LIMIT",
                        "Gemini transcription rate limit reached. StandNote will automatically retry.",
                        ex
                );
            }
            throw new TranscriptionException(
                    HttpStatus.BAD_REQUEST,
                    "GEMINI_INVALID_AUDIO",
                    "Gemini rejected the audio/video stream (HTTP " + code + ").",
                    ex
            );
        } catch (HttpServerErrorException ex) {
            log.error("Gemini transcription upstream error status={}: {}", ex.getStatusCode(), ex.getMessage());
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_UPSTREAM_ERROR",
                    "Gemini service returned a temporary server error.",
                    ex
            );
        } catch (ResourceAccessException ex) {
            log.error("Gemini transcription network/timeout error: {}", ex.getMessage());
            throw new TranscriptionException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "GEMINI_TIMEOUT",
                    "Timed out waiting for Gemini transcription.",
                    ex
            );
        } catch (Exception ex) {
            log.error("Gemini transcription call failed: {}", ex.getMessage());
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "TRANSCRIPTION_PROVIDER_ERROR",
                    "Gemini transcription error: " + ex.getMessage(),
                    ex
            );
        } finally {
            if (uploadedFileName != null) {
                deleteGeminiFileQuietly(apiKey, uploadedFileName);
            }
        }
    }

    private record UploadedGeminiFile(String name, String uri) {}

    private UploadedGeminiFile uploadViaFilesApi(
            String apiKey,
            byte[] audioBytes,
            String mimeType,
            String fileName
    ) throws InterruptedException {
        String uploadInitUrl = deriveRootBaseUrl() + "/upload/v1beta/files";
        String displayName = (fileName != null && !fileName.isBlank()) ? fileName : "meeting-recording";

        ResponseEntity<Void> startRes = rawClient.post()
                .uri(uploadInitUrl)
                .header("x-goog-api-key", apiKey)
                .header("X-Goog-Upload-Protocol", "resumable")
                .header("X-Goog-Upload-Command", "start")
                .header("X-Goog-Upload-Header-Content-Length", String.valueOf(audioBytes.length))
                .header("X-Goog-Upload-Header-Content-Type", mimeType)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("file", Map.of("display_name", displayName)))
                .retrieve()
                .toBodilessEntity();

        String uploadUrl = startRes.getHeaders().getFirst("X-Goog-Upload-URL");
        if (uploadUrl == null || uploadUrl.isBlank()) {
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_UPSTREAM_ERROR",
                    "Gemini Files API did not return an upload URL"
            );
        }

        String uploadBody = rawClient.post()
                .uri(uploadUrl)
                .header("X-Goog-Upload-Offset", "0")
                .header("X-Goog-Upload-Command", "upload, finalize")
                .contentType(MediaType.parseMediaType(mimeType))
                .body(audioBytes)
                .retrieve()
                .body(String.class);

        JsonNode fileNode = objectMapper.readTree(uploadBody).path("file");
        String name = fileNode.path("name").asText("");
        String uri = fileNode.path("uri").asText("");
        String state = fileNode.path("state").asText("ACTIVE");

        if (name.isBlank() || uri.isBlank()) {
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_UPSTREAM_ERROR",
                    "Gemini Files API returned an invalid file descriptor"
            );
        }

        for (int i = 0; i < FILE_ACTIVE_MAX_POLLS && "PROCESSING".equalsIgnoreCase(state); i++) {
            Thread.sleep(FILE_ACTIVE_POLL_DELAY_MS);
            String statusJson = apiClient.get()
                    .uri("/" + name)
                    .header("x-goog-api-key", apiKey)
                    .retrieve()
                    .body(String.class);
            JsonNode statusNode = objectMapper.readTree(statusJson);
            state = statusNode.path("state").asText("ACTIVE");
            if (!statusNode.path("uri").asText("").isBlank()) {
                uri = statusNode.path("uri").asText();
            }
            if ("FAILED".equalsIgnoreCase(state)) {
                throw new TranscriptionException(
                        HttpStatus.BAD_REQUEST,
                        "GEMINI_INVALID_AUDIO",
                        "Gemini could not process the uploaded media file"
                );
            }
        }

        return new UploadedGeminiFile(name, uri);
    }

    private void deleteGeminiFileQuietly(String apiKey, String fileName) {
        try {
            apiClient.delete()
                    .uri("/" + fileName)
                    .header("x-goog-api-key", apiKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.debug("Failed to clean up temporary Gemini file {}: {}", fileName, ex.getMessage());
        }
    }

    private String deriveRootBaseUrl() {
        String base = properties.getBaseUrl() != null
                ? properties.getBaseUrl().trim().replaceAll("/+$", "")
                : "https://generativelanguage.googleapis.com/v1beta";
        if (base.endsWith("/v1beta")) {
            return base.substring(0, base.length() - "/v1beta".length());
        }
        if (base.endsWith("/v1")) {
            return base.substring(0, base.length() - "/v1".length());
        }
        return base;
    }

    private TranscriptionResult parseTranscriptionResponse(String rawResponse, TranscriptionOptions options) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_UPSTREAM_ERROR",
                    "Gemini returned an empty response"
            );
        }

        JsonNode root = objectMapper.readTree(rawResponse);
        JsonNode candidates = root.path("candidates");
        if (candidates.isMissingNode() || !candidates.isArray() || candidates.isEmpty()) {
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_UPSTREAM_ERROR",
                    "Gemini returned no transcription candidates"
            );
        }

        String jsonText = GeminiApiSupport.extractCandidateText(root);
        if (jsonText.isBlank()) {
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_UPSTREAM_ERROR",
                    "Gemini transcription output was empty"
            );
        }

        String cleanJson = GeminiApiSupport.stripMarkdownFences(jsonText);
        JsonNode parsed;
        try {
            parsed = objectMapper.readTree(cleanJson);
        } catch (Exception ex) {
            log.warn("Gemini transcription returned non-JSON text; wrapping as plain transcript");
            String fallbackText = jsonText.trim();
            return TranscriptionResult.builder()
                    .text(fallbackText)
                    .language(options != null && options.getLanguage() != null ? options.getLanguage() : "en")
                    .durationSeconds(0L)
                    .segments(List.of(RawSegmentDto.builder()
                            .id(0)
                            .start(0.0)
                            .end(0.0)
                            .text(fallbackText)
                            .build()))
                    .build();
        }

        String text = parsed.path("text").asText("").trim();
        String language = parsed.path("language").asText("");
        if (language.isBlank()) {
            language = (options != null && options.getLanguage() != null && !options.getLanguage().isBlank())
                    ? options.getLanguage()
                    : "en";
        }
        long durationSeconds = parsed.path("durationSeconds").asLong(0L);

        List<RawSegmentDto> segments = new ArrayList<>();
        JsonNode segArray = parsed.path("segments");
        if (segArray.isArray()) {
            int seq = 0;
            for (JsonNode node : segArray) {
                String segText = node.path("text").asText("").trim();
                if (segText.isEmpty()) continue;
                double start = node.path("start").asDouble(0.0);
                double end = node.path("end").asDouble(start);
                if (end < start) end = start;
                segments.add(RawSegmentDto.builder()
                        .id(seq++)
                        .start(start)
                        .end(end)
                        .text(segText)
                        .build());
            }
        }

        if (text.isBlank() && !segments.isEmpty()) {
            StringBuilder joined = new StringBuilder();
            for (RawSegmentDto seg : segments) {
                if (!joined.isEmpty()) joined.append(" ");
                joined.append(seg.getText());
            }
            text = joined.toString();
        } else if (!text.isBlank() && segments.isEmpty()) {
            segments.add(RawSegmentDto.builder()
                    .id(0)
                    .start(0.0)
                    .end((double) Math.max(0L, durationSeconds))
                    .text(text)
                    .build());
        }

        if (durationSeconds <= 0 && !segments.isEmpty()) {
            Double lastEnd = segments.get(segments.size() - 1).getEnd();
            if (lastEnd != null && lastEnd > 0) {
                durationSeconds = Math.round(Math.ceil(lastEnd));
            }
        }

        log.info("Received Gemini transcription: textLength={}, segmentCount={}, durationSeconds={}",
                text.length(), segments.size(), durationSeconds);

        return TranscriptionResult.builder()
                .text(text)
                .language(language)
                .durationSeconds(durationSeconds)
                .segments(segments)
                .build();
    }

    private static String buildTranscriptionPrompt(TranscriptionOptions options) {
        String langHint = (options != null && options.getLanguage() != null && !options.getLanguage().isBlank())
                ? "Expected primary language code: " + options.getLanguage().trim() + ". "
                : "";
        return """
                Transcribe all spoken words in this recording accurately and verbatim in the language spoken. %s
                If there are multiple speakers, preserve natural sentence boundaries in chronological order.
                Return ONLY a valid JSON object matching this exact schema:
                {
                  "text": "Full verbatim transcript of the recording",
                  "language": "ISO 639-1 language code such as en or hi",
                  "durationSeconds": 0,
                  "segments": [
                    { "id": 0, "start": 0.0, "end": 5.0, "text": "First spoken segment" }
                  ]
                }
                Rules:
                - Timestamps ("start" and "end") must be non-negative seconds in ascending order.
                - If no speech is audible, return {"text": "", "language": "en", "durationSeconds": 0, "segments": []}.
                - Never fabricate dialogue.
                """.formatted(langHint);
    }

    private static String resolveMimeType(String fileName, String contentType) {
        String ct = contentType != null ? contentType.trim().toLowerCase(Locale.ROOT) : "";
        if (ct.contains(";")) {
            ct = ct.substring(0, ct.indexOf(';')).trim();
        }
        if (ct.equals("audio/mp3")) return "audio/mpeg";
        if (ct.equals("audio/x-wav")) return "audio/wav";
        if (ct.equals("audio/x-m4a")) return "audio/mp4";
        if (!ct.isBlank() && !ct.equals("application/octet-stream")) {
            return ct;
        }
        String lower = fileName != null ? fileName.toLowerCase(Locale.ROOT) : "";
        if (lower.endsWith(".mp3")) return "audio/mpeg";
        if (lower.endsWith(".wav")) return "audio/wav";
        if (lower.endsWith(".m4a")) return "audio/mp4";
        if (lower.endsWith(".mp4")) return "video/mp4";
        if (lower.endsWith(".ogg")) return "audio/ogg";
        if (lower.endsWith(".flac")) return "audio/flac";
        return "audio/webm";
    }

    @Override
    public String getProviderName() {
        return "GEMINI";
    }

    @Override
    public String getModelName() {
        return GeminiApiSupport.resolvePrimaryModel(properties);
    }

    @Override
    public boolean isConfigured() {
        return properties.getApiKey() != null && !properties.getApiKey().isBlank();
    }
}
