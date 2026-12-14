package standnote_backend.verification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class VerifyOtpRequestDto {

    @NotNull(message = "Verification challenge ID is required")
    private UUID challengeId;

    @NotBlank(message = "Verification code is required")
    @Pattern(regexp = "^\\d{6}$", message = "Please enter a valid 6-digit verification code")
    private String otp;
}
