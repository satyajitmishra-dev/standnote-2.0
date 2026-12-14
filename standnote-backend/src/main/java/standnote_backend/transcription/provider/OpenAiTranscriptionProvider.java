package standnote_backend.transcription.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import standnote_backend.transcription.config.TranscriptionProperties;
import standnote_backend.transcription.exception.TranscriptionException;

import java.io.InputStream;
import java.time.Duration;

@Slf4j
public class OpenAiTranscriptionProvider implements SpeechToTextProvider {

    private final TranscriptionProperties properties;
    private final RestClient restClient;

    public OpenAiTranscriptionProvider(TranscriptionProperties properties) {
        this.properties = properties;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMs = properties.getOpenai().getTimeoutSeconds() * 1000;
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(properties.getOpenai().getBaseUrl())
                .build();

        log.info("Initialized OpenAI Whisper Transcription Provider with model: {}", properties.getOpenai().getModel());
    }

    @Override
    public TranscriptionResult transcribeAudio(
            InputStream audioStream,
            String fileName,
            String contentType,
            TranscriptionOptions options) {

        String apiKey = properties.getOpenai().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new TranscriptionException("OpenAI API key is not configured");
        }

        try {
            byte[] audioBytes = audioStream.readAllBytes();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

            String safeFileName = sanitizeAsciiFileName(fileName);
            body.add("file", new NamedByteArrayResource(audioBytes, safeFileName));
            body.add("model", properties.getOpenai().getModel());
            body.add("response_format", "verbose_json");

            if (options != null) {
                if (options.getLanguage() != null && !options.getLanguage().isBlank()) {
                    body.add("language", options.getLanguage().trim());
                }
                if (options.getPrompt() != null && !options.getPrompt().isBlank()) {
                    body.add("prompt", options.getPrompt().trim());
                }
                if (options.getTemperature() != null) {
                    body.add("temperature", options.getTemperature());
                }
            }

            log.info("Sending audio transcription request to OpenAI: bytes={}, model={}",
                    audioBytes.length, properties.getOpenai().getModel());

            TranscriptionResult result = restClient.post()
                    .uri("/audio/transcriptions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(TranscriptionResult.class);

            if (result == null || result.getText() == null) {
                throw new TranscriptionException("OpenAI returned an empty transcription response");
            }

            log.info("Received transcription result: textLength={}, segmentCount={}",
                    result.getText().length(), result.getSegments() != null ? result.getSegments().size() : 0);

            return result;

        } catch (TranscriptionException ex) {
            throw ex;
        } catch (HttpClientErrorException ex) {
            int code = ex.getStatusCode().value();
            String respBody = ex.getResponseBodyAsString();
            log.error("OpenAI transcription client error status={}: {}", code, respBody);
            if (code == 401 || code == 403) {
                throw new TranscriptionException(
                        HttpStatus.UNAUTHORIZED,
                        "OPENAI_AUTH_ERROR",
                        "OpenAI API key was rejected (HTTP " + code + "). Check OPENAI_API_KEY.",
                        ex
                );
            }
            if (code == 429) {
                if (respBody != null && (respBody.contains("insufficient_quota") || respBody.contains("credit_balance_exhausted"))) {
                    throw new TranscriptionException(
                            HttpStatus.PAYMENT_REQUIRED,
                            "OPENAI_QUOTA_EXCEEDED",
                            "OpenAI API quota exceeded. Please check OpenAI billing.",
                            ex
                    );
                }
                throw new TranscriptionException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "OPENAI_RATE_LIMITED",
                        "OpenAI transcription rate limit reached.",
                        ex
                );
            }
            throw new TranscriptionException(
                    HttpStatus.BAD_REQUEST,
                    "OPENAI_INVALID_AUDIO",
                    "OpenAI rejected the audio upload (HTTP " + code + ").",
                    ex
            );
        } catch (HttpServerErrorException ex) {
            log.error("OpenAI transcription upstream error status={}: {}", ex.getStatusCode(), ex.getMessage());
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "OPENAI_UPSTREAM_ERROR",
                    "OpenAI speech-to-text service returned a temporary server error.",
                    ex
            );
        } catch (ResourceAccessException ex) {
            log.error("OpenAI transcription network/timeout error: {}", ex.getMessage());
            throw new TranscriptionException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "OPENAI_TIMEOUT",
                    "Timed out waiting for OpenAI transcription.",
                    ex
            );
        } catch (Exception ex) {
            log.error("OpenAI transcription API call failed: {}", ex.getMessage());
            throw new TranscriptionException(
                    HttpStatus.BAD_GATEWAY,
                    "TRANSCRIPTION_PROVIDER_ERROR",
                    "Transcription provider error: " + ex.getMessage(),
                    ex
            );
        }
    }

    private static String sanitizeAsciiFileName(String original) {
        String ext = ".webm";
        if (original != null && !original.isBlank()) {
            int dot = original.lastIndexOf('.');
            if (dot >= 0 && dot < original.length() - 1) {
                String candidate = original.substring(dot).replaceAll("[^a-zA-Z0-9.]", "").toLowerCase();
                if (candidate.length() >= 2 && candidate.length() <= 10) {
                    ext = candidate;
                }
            }
        }
        return "audio" + ext;
    }

    @Override
    public String getProviderName() {
        return "OPENAI_WHISPER";
    }

    @Override
    public String getModelName() {
        return properties.getOpenai().getModel();
    }

    @Override
    public boolean isConfigured() {
        return properties.getOpenai().getApiKey() != null && !properties.getOpenai().getApiKey().isBlank();
    }

    private static class NamedByteArrayResource extends ByteArrayResource {
        private final String filename;

        public NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return this.filename;
        }
    }
}

