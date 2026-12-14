package standnote_backend.transcription.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "transcription")
public class TranscriptionProperties {

    private String provider = "OPENAI_WHISPER";
    private OpenAiProperties openai = new OpenAiProperties();
    private long chunkSizeBytes = 25165824L; // 24 MB
    private int maxRetries = 3;

    @Getter
    @Setter
    public static class OpenAiProperties {
        private String apiKey = "";
        private String baseUrl = "https://api.openai.com/v1";
        private String model = "whisper-1";
        private int timeoutSeconds = 180;
    }
}

