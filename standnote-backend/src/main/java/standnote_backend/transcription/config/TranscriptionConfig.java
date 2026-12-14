package standnote_backend.transcription.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import standnote_backend.summary.config.SummaryProperties;
import standnote_backend.transcription.provider.GeminiTranscriptionProvider;
import standnote_backend.transcription.provider.MockSpeechToTextProvider;
import standnote_backend.transcription.provider.OpenAiTranscriptionProvider;
import standnote_backend.transcription.provider.SpeechToTextProvider;

import java.util.Locale;
import java.util.concurrent.Executor;

@Slf4j
@Configuration
@EnableAsync
@RequiredArgsConstructor
public class TranscriptionConfig {

    private final TranscriptionProperties properties;
    private final SummaryProperties summaryProperties;

    @Bean
    public SpeechToTextProvider speechToTextProvider() {
        String requested = properties.getProvider() != null
                ? properties.getProvider().trim().toUpperCase(Locale.ROOT)
                : "GEMINI";

        boolean hasGeminiKey = summaryProperties.getApiKey() != null
                && !summaryProperties.getApiKey().isBlank();
        boolean hasOpenAiKey = properties.getOpenai().getApiKey() != null
                && !properties.getOpenai().getApiKey().isBlank();

        if ("OPENAI".equals(requested) || "OPENAI_WHISPER".equals(requested)) {
            if (hasOpenAiKey) {
                log.info("Configured production OpenAI SpeechToTextProvider");
                return new OpenAiTranscriptionProvider(properties);
            }
            if (hasGeminiKey) {
                log.warn("OPENAI_API_KEY not configured; falling back to GeminiTranscriptionProvider");
                return new GeminiTranscriptionProvider(summaryProperties);
            }
        }

        if (hasGeminiKey) {
            log.info("Configured production Gemini SpeechToTextProvider");
            return new GeminiTranscriptionProvider(summaryProperties);
        }
        if (hasOpenAiKey) {
            log.warn("GEMINI_API_KEY not configured; falling back to OpenAiTranscriptionProvider");
            return new OpenAiTranscriptionProvider(properties);
        }

        log.warn("Neither GEMINI_API_KEY nor OPENAI_API_KEY configured. Using MockSpeechToTextProvider.");
        return new MockSpeechToTextProvider();
    }

    @Bean(name = "transcriptionTaskExecutor")
    public Executor transcriptionTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("transcription-async-");
        executor.initialize();
        return executor;
    }
}
