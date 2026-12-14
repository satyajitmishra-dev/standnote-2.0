package standnote_backend.invitation.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InvitationTokenRequestDto {

    @NotBlank(message = "Invitation token is required")
    private String token;
}
