package standnote_backend.verification.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.verification.dto.ResendVerificationRequestDto;
import standnote_backend.verification.dto.VerificationResultResponseDto;
import standnote_backend.verification.dto.VerifyEmailLinkRequestDto;
import standnote_backend.verification.dto.VerifyOtpRequestDto;
import standnote_backend.verification.service.EmailVerificationService;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class EmailVerificationController {

    private final EmailVerificationService verificationService;

    @PostMapping("/verify-email/otp")
    public ResponseEntity<VerificationResultResponseDto> verifyOtp(
            @Valid @RequestBody VerifyOtpRequestDto request) {
        return ResponseEntity.ok(verificationService.verifyOtp(request.getChallengeId(), request.getOtp()));
    }

    @PostMapping("/verify-email/link")
    public ResponseEntity<VerificationResultResponseDto> verifyLink(
            @Valid @RequestBody VerifyEmailLinkRequestDto request) {
        return ResponseEntity.ok(verificationService.verifyLink(request.getToken()));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Map<String, Object>> resendVerification(
            @Valid @RequestBody ResendVerificationRequestDto request) {
        verificationService.resendVerification(request.getEmail());
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "If this email belongs to an account awaiting verification, a new verification email will be sent."
        ));
    }
}
