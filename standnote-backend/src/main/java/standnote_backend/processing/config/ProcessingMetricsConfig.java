package standnote_backend.processing.config;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import standnote_backend.processing.enums.ProcessingJobStatus;
import standnote_backend.processing.repository.ProcessingJobRepository;

import java.util.List;

@Configuration
public class ProcessingMetricsConfig {

    @Bean
    public MeterBinder processingJobMetrics(ProcessingJobRepository jobRepository) {
        return registry -> {
            for (ProcessingJobStatus status : List.of(
                    ProcessingJobStatus.PENDING,
                    ProcessingJobStatus.PROCESSING,
                    ProcessingJobStatus.RETRY_SCHEDULED,
                    ProcessingJobStatus.FAILED
            )) {
                Gauge.builder("standnote.processing.jobs", jobRepository, repo -> repo.countByStatus(status))
                        .tag("status", status.name())
                        .description("Number of background processing jobs by status")
                        .register(registry);
            }
        };
    }
}
