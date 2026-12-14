package standnote_backend.processing.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.UUID;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(ProcessingProperties.class)
@RequiredArgsConstructor
public class ProcessingConfig {

    private final ProcessingProperties properties;

    @Bean(name = "processingWorkerId")
    public String processingWorkerId() {
        return "worker-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Bean(name = "processingTaskExecutor")
    public ThreadPoolTaskExecutor processingTaskExecutor() {
        int concurrency = Math.max(1, properties.getWorkerConcurrency());
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(concurrency);
        executor.setMaxPoolSize(concurrency);
        executor.setQueueCapacity(concurrency * 2);
        executor.setThreadNamePrefix("processing-worker-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
