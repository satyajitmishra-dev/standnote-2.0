package standnote_backend.billing.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.billing.dto.BillingPaymentDto;
import standnote_backend.billing.dto.ChangePlanRequestDto;
import standnote_backend.billing.dto.CheckoutRequestDto;
import standnote_backend.billing.dto.CheckoutResponseDto;
import standnote_backend.billing.dto.StorageUsageResponseDto;
import standnote_backend.billing.dto.SubscriptionPlanDto;
import standnote_backend.billing.dto.VerifyPaymentRequestDto;
import standnote_backend.billing.service.BillingService;
import standnote_backend.billing.service.SubscriptionPlanService;
import standnote_backend.billing.service.SubscriptionService;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.UserRepository;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class BillingController {

    private final SubscriptionPlanService planService;
    private final SubscriptionService subscriptionService;
    private final BillingService billingService;
    private final UserRepository userRepository;

    @GetMapping("/subscriptions/plans")
    public ResponseEntity<List<SubscriptionPlanDto>> getPublicPlans() {
        return ResponseEntity.ok(planService.getPublicPlans());
    }

    @GetMapping("/subscriptions/current")
    public ResponseEntity<StorageUsageResponseDto> getCurrentSubscription(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return ResponseEntity.ok(subscriptionService.getStorageAndUsageResponse(user));
    }

    @GetMapping("/subscriptions/usage")
    public ResponseEntity<StorageUsageResponseDto> getUsage(@AuthenticationPrincipal Jwt jwt) {
        return getCurrentSubscription(jwt);
    }

    @PostMapping("/subscriptions/checkout")
    public ResponseEntity<CheckoutResponseDto> createCheckout(
            @Valid @RequestBody CheckoutRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(billingService.initiateCheckout(userId, request));
    }

    @PostMapping("/subscriptions/verify-payment")
    public ResponseEntity<StorageUsageResponseDto> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(billingService.verifyCheckoutPayment(userId, request));
    }

    @GetMapping("/subscriptions/payment-status/{paymentId}")
    public ResponseEntity<BillingPaymentDto> getPaymentStatus(
            @PathVariable UUID paymentId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(billingService.getPaymentStatus(userId, paymentId));
    }

    @PostMapping("/subscriptions/change-plan")
    public ResponseEntity<?> changePlan(
            @Valid @RequestBody ChangePlanRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(billingService.changePlan(userId, request));
    }

    @PostMapping("/subscriptions/cancel")
    public ResponseEntity<StorageUsageResponseDto> cancelAutoPay(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(billingService.cancelAutoPay(userId));
    }

    @GetMapping("/billing/payments")
    public ResponseEntity<Page<BillingPaymentDto>> getPayments(
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(billingService.getPaymentHistory(userId, pageable));
    }

    @GetMapping("/billing/invoices")
    public ResponseEntity<Page<BillingPaymentDto>> getInvoices(
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(billingService.getPaymentHistory(userId, pageable));
    }
}
