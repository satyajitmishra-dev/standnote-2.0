package standnote_backend.verification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationResultResponseDto {

    private boolean success;
    private String message;
    private VerificationData data;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VerificationData {
        private boolean emailVerified;
        private boolean loginRequired;
    }
}
