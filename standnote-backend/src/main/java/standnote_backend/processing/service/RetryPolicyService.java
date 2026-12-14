package standnote_backend.processing.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import standnote_backend.processing.config.ProcessingProperties;
import standnote_backend.storage.exception.InvalidAudioFormatException;
import standnote_backend.storage.exception.StorageOperationException;
import standnote_backend.summary.exception.SummaryException;
import standnote_backend.transcription.exception.TranscriptionException;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class RetryPolicyService {

    private final ProcessingProperties properties;

    public record FailureDecision(
            boolean retryable,
            String errorCode,
            String safeMessage,
            Instant nextAvailableAt
    ) {}

    public FailureDecision evaluate(Throwable ex, int currentAttemptCount) {
        return evaluate(ex, currentAttemptCount, properties.getJobMaxAttempts());
    }

    public FailureDecision evaluate(Throwable ex, int currentAttemptCount, int maxAttempts) {
        Throwable root = unwrap(ex);

        if (isPermanentFailure(root)) {
            return new FailureDecision(
                    false,
                    extractErrorCode(root, "PERMANENT_PROCESSING_ERROR"),
                    toSafeClientMessage(root, false, false),
                    null
            );
        }

        if (isRetryableFailure(root)) {
            if (currentAttemptCount >= maxAttempts) {
                return new FailureDecision(
                        false,
                        extractErrorCode(root, "MAX_RETRIES_EXCEEDED"),
                        toSafeClientMessage(root, false, true),
                        null
                );
            }
            Duration retryAfter = extractRetryAfter(root);
            Duration delay = retryAfter != null ? retryAfter : computeBackoffWithJitter(currentAttemptCount);
            return new FailureDecision(
                    true,
                    extractErrorCode(root, "TRANSIENT_PROVIDER_ERROR"),
                    toSafeClientMessage(root, true, false),
                    Instant.now().plus(delay)
            );
        }

        return new FailureDecision(
                false,
                extractErrorCode(root, "PROCESSING_FAILED"),
                toSafeClientMessage(root, false, false),
                null
        );
    }

    public Duration computeBackoffWithJitter(int attemptCount) {
        long initialMs = Math.max(1000L, properties.getRetryInitialDelay().toMillis());
        long maxMs = Math.max(initialMs, properties.getRetryMaxDelay().toMillis());

        int exponent = Math.max(0, Math.min(attemptCount - 1, 10));
        long baseMs = Math.min(maxMs, initialMs * (1L << exponent));

        // Add 0% to 25% random jitter to avoid thundering herds
        double jitterFactor = 1.0 + ThreadLocalRandom.current().nextDouble(0.0, 0.25);
        long withJitterMs = Math.min(maxMs, (long) (baseMs * jitterFactor));
        return Duration.ofMillis(withJitterMs);
    }

    private boolean isPermanentFailure(Throwable ex) {
        if (ex instanceof InvalidAudioFormatException || ex instanceof IllegalStateException
                || ex instanceof IllegalArgumentException) {
            return true;
        }
        if (ex instanceof HttpClientErrorException clientEx) {
            int code = clientEx.getStatusCode().value();
            return code != 429 && code != 408;
        }
        if (ex instanceof SummaryException summaryEx && summaryEx.getStatus() != null) {
            int code = summaryEx.getStatus().value();
            return code >= 400 && code < 500 && code != 429 && code != 408;
        }
        if (ex instanceof TranscriptionException txEx && txEx.getStatus() != null) {
            int code = txEx.getStatus().value();
            return code >= 400 && code < 500 && code != 429 && code != 408;
        }
        return false;
    }

    private boolean isRetryableFailure(Throwable ex) {
        if (ex instanceof ResourceAccessException || ex instanceof SocketTimeoutException
                || ex instanceof IOException || ex instanceof HttpServerErrorException
                || ex instanceof StorageOperationException) {
            return true;
        }
        if (ex instanceof HttpClientErrorException clientEx) {
            int code = clientEx.getStatusCode().value();
            return code == 429 || code == 408;
        }
        if (ex instanceof SummaryException summaryEx && summaryEx.getStatus() != null) {
            int code = summaryEx.getStatus().value();
            return code == 429 || code == 408 || code >= 500;
        }
        if (ex instanceof TranscriptionException txEx) {
            if (txEx.getStatus() == null) {
                return true;
            }
            int code = txEx.getStatus().value();
            return code == 429 || code == 408 || code >= 500;
        }
        return false;
    }

    private Duration extractRetryAfter(Throwable ex) {
        if (ex instanceof HttpStatusCodeException statusEx) {
            HttpHeaders headers = statusEx.getResponseHeaders();
            if (headers != null) {
                String value = headers.getFirst(HttpHeaders.RETRY_AFTER);
                if (value != null && !value.isBlank()) {
                    try {
                        long seconds = Long.parseLong(value.trim());
                        long cappedMs = Math.min(
                                properties.getRetryMaxDelay().toMillis(),
                                Math.max(1000L, seconds * 1000L)
                        );
                        return Duration.ofMillis(cappedMs);
                    } catch (NumberFormatException ignored) {
                        // Fall back to exponential backoff
                    }
                }
            }
        }
        return null;
    }

    private String extractErrorCode(Throwable ex, String fallback) {
        if (ex instanceof SummaryException s && s.getErrorCode() != null) {
            return s.getErrorCode();
        }
        if (ex instanceof TranscriptionException t && t.getErrorCode() != null) {
            return t.getErrorCode();
        }
        if (ex instanceof HttpClientErrorException.TooManyRequests) {
            return "AI_PROVIDER_RATE_LIMITED";
        }
        if (ex instanceof HttpServerErrorException) {
            return "AI_PROVIDER_UNAVAILABLE";
        }
        return fallback;
    }

    private String toSafeClientMessage(Throwable ex, boolean willRetry, boolean retriesExhausted) {
        if (ex instanceof InvalidAudioFormatException) {
            return "The uploaded audio format is not supported.";
        }
        if (ex instanceof TranscriptionException txEx) {
            if ("OPENAI_AUTH_ERROR".equals(txEx.getErrorCode())
                    || "GEMINI_AUTH_ERROR".equals(txEx.getErrorCode())) {
                return "Speech-to-text API credentials are invalid or missing.";
            }
            if ("OPENAI_QUOTA_EXCEEDED".equals(txEx.getErrorCode())
                    || "GEMINI_QUOTA_EXCEEDED".equals(txEx.getErrorCode())) {
                return "Speech-to-text API quota exceeded. Please check your AI provider billing.";
            }
            if ("GEMINI_MODEL_NOT_FOUND".equals(txEx.getErrorCode())) {
                return "Configured AI model is unavailable. Please update the GEMINI_MODEL setting.";
            }
            if ("OPENAI_INVALID_AUDIO".equals(txEx.getErrorCode())
                    || "GEMINI_INVALID_AUDIO".equals(txEx.getErrorCode())) {
                return "The uploaded audio or video stream could not be decoded for transcription.";
            }
        }
        if (willRetry) {
            return "Temporary processing delay. StandNote will automatically retry.";
        }
        if (retriesExhausted) {
            return "Processing failed after multiple automatic retries. Your recording is saved — click Retry to run again.";
        }
        return "We couldn't generate your meeting notes. Your recording is still available, and you can try again.";
    }

    private static Throwable unwrap(Throwable ex) {
        Throwable current = ex;
        while (current.getCause() != null && current.getCause() != current
                && !(current instanceof SummaryException)
                && !(current instanceof TranscriptionException)) {
            current = current.getCause();
        }
        return current;
    }
}
