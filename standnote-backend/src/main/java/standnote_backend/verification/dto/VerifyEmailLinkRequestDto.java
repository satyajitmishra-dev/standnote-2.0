package standnote_backend.verification.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerifyEmailLinkRequestDto {

    @NotBlank(message = "Verification token is required")
    private String token;
}
