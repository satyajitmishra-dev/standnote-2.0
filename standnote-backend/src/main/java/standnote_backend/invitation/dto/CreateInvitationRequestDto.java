package standnote_backend.invitation.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import standnote_backend.entity.organization.OrganizationRole;

@Getter
@Setter
public class CreateInvitationRequestDto {

    @NotBlank(message = "Email is required")
    @Email(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Please enter a valid email address")
    @Size(max = 255)
    private String email;

    @NotNull(message = "Role is required")
    private OrganizationRole role;
}
