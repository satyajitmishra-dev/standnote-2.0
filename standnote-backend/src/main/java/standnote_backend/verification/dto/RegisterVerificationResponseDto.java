package standnote_backend.verification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterVerificationResponseDto {

    private boolean success;
    private String message;
    private RegisterData data;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RegisterData {
        private String email;
        private boolean emailVerified;
        private boolean verificationRequired;
        private UUID verificationChallengeId;
        private String emailStatus;
        private int resendAvailableInSeconds;
    }
}
