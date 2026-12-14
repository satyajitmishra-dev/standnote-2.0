package standnote_backend.invitation.config;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "organization.invitation")
public class InvitationProperties {

    @Min(1)
    private int expirationHours = 72;

    @Min(1)
    private int resendCooldownSeconds = 60;

    @Min(1)
    private int maxResendsPerHour = 5;
}
