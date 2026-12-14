package standnote_backend.summary.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "gemini")
public class SummaryProperties {

    private String apiKey = "";
    private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";
    private String model = "gemini-3.5-flash-lite";
    private String fallbackModels = "gemini-2.5-flash-lite,gemini-3-flash-preview";
    private int timeoutSeconds = 180;
    private double temperature = 0.2;
    private int maxChunkTokens = 25000;
}

