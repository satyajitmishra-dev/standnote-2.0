package standnote_backend.email.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import standnote_backend.email.config.EmailProperties;
import standnote_backend.email.entity.EmailOutbox;
import standnote_backend.email.enums.EmailType;
import standnote_backend.email.provider.ResendEmailProvider;
import standnote_backend.email.service.EmailOutboxService;
import standnote_backend.email.service.EmailPayloadCryptoService;
import standnote_backend.email.service.EmailTemplateService;
import standnote_backend.invitation.entity.OrganizationInvitation;
import standnote_backend.invitation.enums.InvitationStatus;
import standnote_backend.invitation.repository.OrganizationInvitationRepository;
import standnote_backend.verification.entity.EmailVerificationChallenge;
import standnote_backend.verification.repository.EmailVerificationChallengeRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailDeliveryWorker {

    private final EmailOutboxService outboxService;
    private final EmailPayloadCryptoService cryptoService;
    private final EmailTemplateService templateService;
    private final ResendEmailProvider resendProvider;
    private final EmailProperties emailProperties;
    private final EmailVerificationChallengeRepository challengeRepository;
    private final OrganizationInvitationRepository invitationRepository;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public void deliver(EmailOutbox item, String leaseOwner) {
        long claimVersion = item.getClaimVersion();
        try {
            if (!isRelatedResourceStillValid(item)) {
                outboxService.markCancelled(item.getId(), leaseOwner, claimVersion, "RESOURCE_NO_LONGER_VALID");
                return;
            }

            String decryptedJson = cryptoService.decrypt(item.getEncryptedPayload());
            if (decryptedJson == null) {
                outboxService.markDeliveryFailure(item.getId(), leaseOwner, claimVersion,
                        false, "MISSING_EMAIL_PAYLOAD", "Email payload is missing", null);
                return;
            }

            JsonNode payload = objectMapper.readTree(decryptedJson);
            EmailTemplateService.RenderedEmail rendered = render(item.getEmailType(), payload);

            String providerEmailId = resendProvider.sendEmail(
                    item.getRecipientEmail(),
                    rendered.subject(),
                    rendered.html(),
                    rendered.text(),
                    item.getIdempotencyKey()
            );

            outboxService.markAcceptedByProvider(item.getId(), leaseOwner, claimVersion, providerEmailId);
            log.info("Email outbox id={} accepted by Resend (providerId={})", item.getId(), providerEmailId);
        } catch (ResendEmailProvider.EmailDeliveryException ex) {
            log.warn("Email delivery failed for outboxId={}, code={}, retryable={}: {}",
                    item.getId(), ex.getErrorCode(), ex.isRetryable(), ex.getMessage());
            outboxService.markDeliveryFailure(
                    item.getId(),
                    leaseOwner,
                    claimVersion,
                    ex.isRetryable(),
                    ex.getErrorCode(),
                    ex.getMessage(),
                    ex.getRetryAfter()
            );
        } catch (Exception ex) {
            log.error("Unexpected email delivery failure for outboxId={}: {}", item.getId(), ex.getMessage());
            outboxService.markDeliveryFailure(
                    item.getId(),
                    leaseOwner,
                    claimVersion,
                    false,
                    "EMAIL_DELIVERY_ERROR",
                    "Email could not be delivered",
                    null
            );
        }
    }

    private boolean isRelatedResourceStillValid(EmailOutbox item) {
        UUID resourceId = item.getRelatedResourceId();
        if (resourceId == null) return true;

        Instant now = Instant.now();
        if (item.getEmailType() == EmailType.EMAIL_VERIFICATION) {
            EmailVerificationChallenge challenge = challengeRepository.findById(resourceId).orElse(null);
            return challenge != null
                    && challenge.isActive()
                    && challenge.getTokenExpiresAt().isAfter(now);
        }
        if (item.getEmailType() == EmailType.ORGANIZATION_INVITATION) {
            OrganizationInvitation inv = invitationRepository.findById(resourceId).orElse(null);
            return inv != null
                    && inv.getStatus() == InvitationStatus.PENDING
                    && inv.getExpiresAt().isAfter(now);
        }
        return true;
    }

    private EmailTemplateService.RenderedEmail render(EmailType emailType, JsonNode payload) {
        return switch (emailType) {
            case EMAIL_VERIFICATION -> templateService.renderVerificationEmail(
                    payload.path("fullName").asText("there"),
                    payload.path("otp").asText(),
                    payload.path("rawToken").asText(),
                    emailProperties.getVerification().getOtpExpirationMinutes(),
                    emailProperties.getVerification().getLinkExpirationMinutes()
            );
            case WELCOME -> templateService.renderWelcomeEmail(
                    payload.path("fullName").asText("there")
            );
            case ORGANIZATION_INVITATION -> templateService.renderInvitationEmail(
                    payload.path("organizationName").asText("Workspace"),
                    payload.path("inviterName").asText("A teammate"),
                    payload.path("role").asText("MEMBER"),
                    payload.path("rawToken").asText(),
                    payload.path("expirationHours").asInt(72)
            );
            case MEETING_NOTES_READY -> templateService.renderMeetingNotesReadyEmail(
                    payload.path("fullName").asText("there"),
                    payload.path("organizationName").asText("StandNote Workspace"),
                    payload.path("meetingId").asText(""),
                    payload.path("meetingTitle").asText("Your meeting")
            );
            case BILLING_SUBSCRIPTION_ACTIVATED,
                    BILLING_PAYMENT_SUCCESS,
                    BILLING_PAYMENT_FAILED,
                    BILLING_SUBSCRIPTION_CANCELLED,
                    BILLING_SUBSCRIPTION_EXPIRED,
                    BILLING_STORAGE_WARNING -> templateService.renderBillingEmail(
                    emailType,
                    payload
            );
        };
    }
}
