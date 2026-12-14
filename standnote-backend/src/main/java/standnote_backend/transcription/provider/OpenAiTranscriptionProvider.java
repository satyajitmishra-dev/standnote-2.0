package standnote_backend.transcription.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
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

            String safeFileName = (fileName != null && !fileName.isBlank()) ? fileName : "audio.webm";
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

        } catch (Exception ex) {
            log.error("OpenAI transcription API call failed: {}", ex.getMessage());
            throw new TranscriptionException("Transcription provider error: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String getProviderName() {
        return "OPENAI_WHISPER";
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

