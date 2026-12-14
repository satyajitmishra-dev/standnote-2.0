package standnote_backend.health;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Periodically sends an HTTP GET request to the configured public health endpoint
 * every 13 minutes (780,000 ms) to reduce idle spin-down on Render free tier.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.keep-alive.enabled", havingValue = "true")
public class KeepAliveScheduler {

    private final String keepAliveUrl;
    private final RestClient restClient;

    public KeepAliveScheduler(@Value("${app.keep-alive.url:}") String keepAliveUrl) {
        this.keepAliveUrl = keepAliveUrl != null ? keepAliveUrl.trim() : "";

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(10000);

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    @Scheduled(
            initialDelayString = "${app.keep-alive.initial-delay-ms:780000}",
            fixedDelayString = "${app.keep-alive.interval-ms:780000}"
    )
    public void pingHealthEndpoint() {
        if (keepAliveUrl.isBlank()) {
            log.debug("Keep-alive enabled but app.keep-alive.url is blank; skipping ping.");
            return;
        }

        String targetUrl = keepAliveUrl.endsWith("/api/v1/health")
                ? keepAliveUrl
                : keepAliveUrl.replaceAll("/+$", "") + "/api/v1/health";

        try {
            restClient.get()
                    .uri(targetUrl)
                    .retrieve()
                    .toBodilessEntity();
            log.debug("Keep-alive ping succeeded: {}", targetUrl);
        } catch (Exception ex) {
            log.warn("Keep-alive ping failed for {}: {}", targetUrl, ex.getMessage());
        }
    }
}
