package standnote_backend.email.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import standnote_backend.invitation.config.InvitationProperties;

import java.util.UUID;

@Configuration
@EnableConfigurationProperties({EmailProperties.class, InvitationProperties.class})
@RequiredArgsConstructor
public class EmailConfig {

    @Bean(name = "emailWorkerId")
    public String emailWorkerId() {
        return "email-worker-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Bean(name = "emailTaskExecutor")
    public ThreadPoolTaskExecutor emailTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(20);
        executor.setThreadNamePrefix("email-delivery-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.initialize();
        return executor;
    }
}
