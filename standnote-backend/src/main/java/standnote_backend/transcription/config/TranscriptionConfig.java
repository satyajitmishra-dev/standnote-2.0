package standnote_backend.transcription.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import standnote_backend.transcription.provider.MockSpeechToTextProvider;
import standnote_backend.transcription.provider.OpenAiTranscriptionProvider;
import standnote_backend.transcription.provider.SpeechToTextProvider;

import java.util.concurrent.Executor;

@Slf4j
@Configuration
@EnableAsync
@RequiredArgsConstructor
public class TranscriptionConfig {

    private final TranscriptionProperties properties;

    @Bean
    public SpeechToTextProvider speechToTextProvider() {
        String apiKey = properties.getOpenai().getApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            log.info("Configured production OpenAI SpeechToTextProvider");
            return new OpenAiTranscriptionProvider(properties);
        } else {
            log.warn("OpenAI API key (OPENAI_API_KEY) not configured. Using MockSpeechToTextProvider for local processing.");
            return new MockSpeechToTextProvider();
        }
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

