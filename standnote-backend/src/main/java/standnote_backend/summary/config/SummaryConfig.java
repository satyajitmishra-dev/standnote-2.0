package standnote_backend.summary.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import standnote_backend.summary.provider.GeminiMeetingIntelligenceProvider;
import standnote_backend.summary.provider.MeetingIntelligenceProvider;
import standnote_backend.summary.provider.MockMeetingIntelligenceProvider;

import java.util.concurrent.Executor;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class SummaryConfig {

    private final SummaryProperties properties;

    @Bean
    public MeetingIntelligenceProvider meetingIntelligenceProvider() {
        String apiKey = properties.getApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            log.info("Configured production GeminiMeetingIntelligenceProvider with model={}", properties.getModel());
            return new GeminiMeetingIntelligenceProvider(properties);
        } else {
            log.warn("Gemini API key (GEMINI_API_KEY) not configured. Using MockMeetingIntelligenceProvider for local intelligence processing.");
            return new MockMeetingIntelligenceProvider();
        }
    }

    @Bean(name = "summaryTaskExecutor")
    public Executor summaryTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("summary-async-");
        executor.initialize();
        return executor;
    }
}

