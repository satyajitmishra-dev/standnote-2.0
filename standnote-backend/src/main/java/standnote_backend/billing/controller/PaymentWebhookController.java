package standnote_backend.billing.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.billing.service.RazorpayWebhookService;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/webhooks")
public class PaymentWebhookController {

    private final RazorpayWebhookService webhookService;

    @PostMapping("/razorpay")
    public ResponseEntity<Map<String, String>> handleRazorpayWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {

        webhookService.processWebhook(rawPayload, signature, eventId);
        return ResponseEntity.ok(Map.of("status", "ok"));
    }
}
