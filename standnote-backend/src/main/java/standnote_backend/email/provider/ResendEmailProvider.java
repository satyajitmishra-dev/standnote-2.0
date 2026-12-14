package standnote_backend.email.provider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import standnote_backend.email.config.EmailProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResendEmailProvider {

    private final EmailProperties properties;
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public static class EmailDeliveryException extends RuntimeException {
        private final boolean retryable;
        private final String errorCode;
        private final Duration retryAfter;

        public EmailDeliveryException(boolean retryable, String errorCode, String message, Duration retryAfter, Throwable cause) {
            super(message, cause);
            this.retryable = retryable;
            this.errorCode = errorCode;
            this.retryAfter = retryAfter;
        }

        public boolean isRetryable() {
            return retryable;
        }

        public String getErrorCode() {
            return errorCode;
        }

        public Duration getRetryAfter() {
            return retryAfter;
        }
    }

    public String sendEmail(
            String toEmail,
            String subject,
            String htmlBody,
            String textBody,
            String idempotencyKey
    ) {
        String apiKey = properties.getResend().getApiKey();
        String fromAddress = properties.getFromAddress();
        if (apiKey == null || apiKey.isBlank()) {
            throw new EmailDeliveryException(false, "RESEND_NOT_CONFIGURED",
                    "Resend API key is not configured", null, null);
        }
        if (fromAddress == null || fromAddress.isBlank()) {
            throw new EmailDeliveryException(false, "EMAIL_FROM_NOT_CONFIGURED",
                    "Sender email address is not configured", null, null);
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        int timeoutMs = Math.max(1, properties.getResend().getTimeoutSeconds()) * 1000;
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);

        RestClient restClient = RestClient.builder()
                .baseUrl(properties.getResend().getBaseUrl())
                .requestFactory(requestFactory)
                .build();

        String fromName = properties.getFromName() != null && !properties.getFromName().isBlank()
                ? properties.getFromName().trim()
                : "StandNote";

        Map<String, Object> body = new HashMap<>();
        body.put("from", fromName + " <" + fromAddress.trim() + ">");
        body.put("to", List.of(toEmail));
        body.put("subject", subject);
        body.put("html", htmlBody);
        body.put("text", textBody);
        if (properties.getReplyTo() != null && !properties.getReplyTo().isBlank()) {
            body.put("reply_to", properties.getReplyTo().trim());
        }

        try {
            String rawResponse = restClient.post()
                    .uri("/emails")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim())
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            if (rawResponse != null && !rawResponse.isBlank()) {
                JsonNode node = objectMapper.readTree(rawResponse);
                if (node.has("id")) {
                    return node.get("id").asText();
                }
            }
            return null;
        } catch (HttpClientErrorException.TooManyRequests ex) {
            Duration retryAfter = parseRetryAfter(ex.getResponseHeaders());
            throw new EmailDeliveryException(true, "RESEND_RATE_LIMITED",
                    "Email provider rate limit reached", retryAfter, ex);
        } catch (HttpClientErrorException ex) {
            int code = ex.getStatusCode().value();
            boolean retryable = code == 408;
            String errCode = (code == 401 || code == 403)
                    ? "RESEND_AUTH_ERROR"
                    : code == 422 ? "RESEND_VALIDATION_ERROR" : "RESEND_CLIENT_ERROR";
            throw new EmailDeliveryException(retryable, errCode,
                    "Email provider rejected request (HTTP " + code + ")", null, ex);
        } catch (HttpServerErrorException ex) {
            throw new EmailDeliveryException(true, "RESEND_SERVER_ERROR",
                    "Email provider temporary error (HTTP " + ex.getStatusCode().value() + ")", null, ex);
        } catch (ResourceAccessException ex) {
            throw new EmailDeliveryException(true, "RESEND_NETWORK_ERROR",
                    "Unable to reach email provider", null, ex);
        } catch (Exception ex) {
            throw new EmailDeliveryException(false, "RESEND_UNEXPECTED_ERROR",
                    "Unexpected email delivery failure", null, ex);
        }
    }

    private static Duration parseRetryAfter(HttpHeaders headers) {
        if (headers == null) return null;
        String value = headers.getFirst(HttpHeaders.RETRY_AFTER);
        if (value == null || value.isBlank()) return null;
        try {
            long sec = Math.max(1L, Long.parseLong(value.trim()));
            return Duration.ofSeconds(sec);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
