package standnote_backend.billing.provider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import standnote_backend.billing.config.RazorpayProperties;
import standnote_backend.billing.enums.BillingCycle;
import standnote_backend.billing.enums.SubscriptionPlanCode;
import standnote_backend.exception.ApiException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RazorpayPaymentProvider {

    private final RazorpayProperties properties;
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public void assertConfigured() {
        if (!properties.isEnabled()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_DISABLED",
                    "Online payments are currently disabled in this environment.");
        }
        if (isBlank(properties.getRazorpay().getKeyId()) || isBlank(properties.getRazorpay().getKeySecret())) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_NOT_CONFIGURED",
                    "Razorpay merchant credentials are not configured.");
        }
    }

    public String resolvePlanId(SubscriptionPlanCode planCode, BillingCycle cycle, boolean flowOfferEnabled) {
        RazorpayProperties.Razorpay rzp = properties.getRazorpay();
        String planId = switch (planCode) {
            case SPARK -> "";
            case FLOW -> cycle == BillingCycle.YEARLY
                    ? rzp.getFlowYearlyPlanId()
                    : (flowOfferEnabled ? rzp.getFlowOfferMonthlyPlanId() : rzp.getFlowMonthlyPlanId());
            case SUMMIT -> cycle == BillingCycle.YEARLY
                    ? rzp.getSummitYearlyPlanId()
                    : rzp.getSummitMonthlyPlanId();
        };
        if (isBlank(planId)) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "RAZORPAY_PLAN_NOT_CONFIGURED",
                    "Razorpay plan ID is not configured for " + planCode + " (" + cycle + ").");
        }
        return planId.trim();
    }

    public JsonNode createSubscription(String planId, int totalCount, Map<String, String> notes) {
        assertConfigured();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("plan_id", planId);
        body.put("total_count", Math.max(1, totalCount));
        body.put("quantity", 1);
        body.put("customer_notify", 1);
        if (notes != null && !notes.isEmpty()) {
            body.put("notes", notes);
        }

        try {
            String raw = buildClient().post()
                    .uri("/subscriptions")
                    .header(HttpHeaders.AUTHORIZATION, basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            log.error("Failed to create Razorpay subscription for planId={}: {}", planId, ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "Unable to initiate Razorpay subscription checkout. Please try again.");
        }
    }

    public JsonNode fetchSubscription(String subscriptionId) {
        assertConfigured();
        try {
            String raw = buildClient().get()
                    .uri("/subscriptions/{id}", subscriptionId)
                    .header(HttpHeaders.AUTHORIZATION, basicAuthHeader())
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            log.error("Failed to fetch Razorpay subscription {}: {}", subscriptionId, ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "Unable to verify subscription status with Razorpay.");
        }
    }

    public JsonNode fetchPayment(String paymentId) {
        assertConfigured();
        try {
            String raw = buildClient().get()
                    .uri("/payments/{id}", paymentId)
                    .header(HttpHeaders.AUTHORIZATION, basicAuthHeader())
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            log.error("Failed to fetch Razorpay payment {}: {}", paymentId, ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_VERIFICATION_FAILED",
                    "Unable to retrieve payment verification details from Razorpay.");
        }
    }

    public JsonNode cancelSubscription(String subscriptionId, boolean cancelAtCycleEnd) {
        assertConfigured();
        Map<String, Object> body = Map.of("cancel_at_cycle_end", cancelAtCycleEnd ? 1 : 0);
        try {
            String raw = buildClient().post()
                    .uri("/subscriptions/{id}/cancel", subscriptionId)
                    .header(HttpHeaders.AUTHORIZATION, basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            log.error("Failed to cancel Razorpay subscription {}: {}", subscriptionId, ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "Unable to cancel subscription with Razorpay right now.");
        }
    }

    public boolean verifyCheckoutSignature(String paymentId, String subscriptionId, String signature) {
        if (isBlank(paymentId) || isBlank(subscriptionId) || isBlank(signature)
                || isBlank(properties.getRazorpay().getKeySecret())) {
            return false;
        }
        String payload = paymentId + "|" + subscriptionId;
        String expected = hmacSha256Hex(payload, properties.getRazorpay().getKeySecret());
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public boolean verifyWebhookSignature(String rawBody, String signature) {
        if (isBlank(rawBody) || isBlank(signature)
                || isBlank(properties.getRazorpay().getWebhookSecret())) {
            return false;
        }
        String expected = hmacSha256Hex(rawBody, properties.getRazorpay().getWebhookSecret());
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    private RestClient buildClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(20000);
        return RestClient.builder()
                .baseUrl(properties.getRazorpay().getBaseUrl())
                .requestFactory(factory)
                .build();
    }

    private String basicAuthHeader() {
        String creds = properties.getRazorpay().getKeyId().trim() + ":" + properties.getRazorpay().getKeySecret().trim();
        return "Basic " + Base64.getEncoder().encodeToString(creds.getBytes(StandardCharsets.UTF_8));
    }

    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.trim().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC-SHA256 verification failed", ex);
        }
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
