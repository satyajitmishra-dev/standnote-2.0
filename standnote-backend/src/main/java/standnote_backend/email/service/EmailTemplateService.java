package standnote_backend.email.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import standnote_backend.email.enums.EmailType;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

@Service
public class EmailTemplateService {

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    public record RenderedEmail(String subject, String html, String text) {}

    private record DetailRow(String label, String value) {}

    private record BrandBadge(String label, String bgHex, String textHex, String borderHex) {
        static BrandBadge primary(String label) {
            return new BrandBadge(label, "#EAF3FF", "#0066CC", "#BFDFFF");
        }

        static BrandBadge success(String label) {
            return new BrandBadge(label, "#ECFDF3", "#027A48", "#ABEFC6");
        }

        static BrandBadge warning(String label) {
            return new BrandBadge(label, "#FFFAEB", "#B54708", "#FEDF89");
        }

        static BrandBadge danger(String label) {
            return new BrandBadge(label, "#FEF3F2", "#B42318", "#FECDCA");
        }
    }

    public RenderedEmail renderVerificationEmail(
            String fullName,
            String otp,
            String rawToken,
            int otpExpirationMinutes,
            int linkExpirationMinutes
    ) {
        String displayName = fallbackName(fullName);
        String safeOtp = escape(otp);
        String verifyUrl = buildTrustedUrl("/verify-email?token=" + rawToken);

        String otpBlock = """
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" class="sn-panel" style="margin:24px 0;background-color:#F7FAFF;border:1px solid #DCE8FF;border-radius:14px;">
              <tr>
                <td align="center" style="padding:22px 16px;">
                  <div class="sn-muted" style="font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:1.2px;color:#667085;margin-bottom:8px;">
                    6-Digit Verification Code
                  </div>
                  <div class="sn-title" style="font-family:ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,monospace;font-size:32px;font-weight:700;letter-spacing:8px;color:#171B2B;line-height:1.2;">
                    %s
                  </div>
                  <div class="sn-muted" style="font-size:12px;color:#667085;margin-top:10px;">
                    Expires in %d minutes
                  </div>
                </td>
              </tr>
            </table>
            """.formatted(safeOtp, otpExpirationMinutes);

        String bodyHtml = """
            <p class="sn-text" style="margin:0 0 16px 0;font-size:15px;line-height:1.65;color:#475467;">
              Hi %s,
            </p>
            <p class="sn-text" style="margin:0 0 8px 0;font-size:15px;line-height:1.65;color:#475467;">
              Welcome to <strong>StandNote 2.0</strong>. Confirm your email address to unlock your workspace, Chrome extension capture, and automated AI meeting notes.
            </p>
            %s
            %s
            <p class="sn-muted" style="margin:20px 0 0 0;font-size:12px;line-height:1.6;color:#667085;">
              This verification button expires in %d minutes. If you did not create a StandNote account, you can safely ignore this email.
            </p>
            %s
            """.formatted(
                escape(displayName),
                otpBlock,
                renderPrimaryButton("Verify Email Address", verifyUrl),
                linkExpirationMinutes,
                renderFallbackUrlBlock(verifyUrl)
        );

        String subject = "Verify your StandNote email address";
        String preheader = "Your verification code is ready — verify your email to activate StandNote.";
        String html = wrapInBrandLayout(
                preheader,
                BrandBadge.primary("Account Security"),
                "Verify your email address",
                bodyHtml
        );

        String text = """
            StandNote 2.0 — Verify your email address

            Hi %s,

            Confirm your email address to activate your StandNote workspace:

            6-digit verification code: %s (expires in %d minutes)

            Or verify with one click (expires in %d minutes):
            %s

            If you did not create a StandNote account, you can safely ignore this message.
            """.formatted(
                sanitizeText(displayName),
                sanitizeText(otp),
                otpExpirationMinutes,
                linkExpirationMinutes,
                verifyUrl
        );

        return new RenderedEmail(subject, html, text);
    }

    public RenderedEmail renderWelcomeEmail(String fullName) {
        String displayName = fallbackName(fullName);
        String dashboardUrl = buildTrustedUrl("/app");
        String pricingUrl = buildTrustedUrl("/pricing");

        String stepsHtml = """
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" class="sn-panel" style="margin:22px 0;background-color:#F7FAFF;border:1px solid #DCE8FF;border-radius:14px;">
              <tr>
                <td style="padding:18px 20px;">
                  <div class="sn-title" style="font-size:13px;font-weight:700;color:#171B2B;margin-bottom:10px;">
                    Three ways to get value in your first 5 minutes
                  </div>
                  <p class="sn-text" style="margin:0 0 8px 0;font-size:13px;line-height:1.55;color:#475467;">
                    <strong style="color:#0084FF;">1. Capture live Google Meet calls:</strong> Install the StandNote Chrome Extension and record with one click.
                  </p>
                  <p class="sn-text" style="margin:0 0 8px 0;font-size:13px;line-height:1.55;color:#475467;">
                    <strong style="color:#0084FF;">2. Upload any audio or video:</strong> Drop MP3, WAV, M4A, or MP4 recordings into your Meeting Vault.
                  </p>
                  <p class="sn-text" style="margin:0;font-size:13px;line-height:1.55;color:#475467;">
                    <strong style="color:#0084FF;">3. Review structured intelligence:</strong> Receive Whisper transcripts, Gemini briefs, decisions, and action items automatically.
                  </p>
                </td>
              </tr>
            </table>
            """;

        String bodyHtml = """
            <p class="sn-text" style="margin:0 0 14px 0;font-size:15px;line-height:1.65;color:#475467;">
              Hi %s,
            </p>
            <p class="sn-text" style="margin:0 0 8px 0;font-size:15px;line-height:1.65;color:#475467;">
              Your email is verified and your <strong>StandNote 2.0</strong> workspace is active on our Spark tier. You are ready to turn every team conversation into clear, accountable execution.
            </p>
            %s
            %s
            <p class="sn-muted" style="margin:18px 0 0 0;font-size:12px;line-height:1.6;color:#667085;">
              Need more monthly transcription minutes or larger uploads? Explore plans anytime at <a href="%s" style="color:#0084FF;text-decoration:none;font-weight:600;">StandNote Pricing</a>.
            </p>
            """.formatted(
                escape(displayName),
                stepsHtml,
                renderPrimaryButton("Open Your Workspace", dashboardUrl),
                escape(pricingUrl)
        );

        String subject = "Welcome to StandNote 2.0 — your workspace is ready";
        String preheader = "Your email is verified. Capture meetings and unlock automated AI notes.";
        String html = wrapInBrandLayout(
                preheader,
                BrandBadge.success("Workspace Active"),
                "Welcome to StandNote 2.0",
                bodyHtml
        );

        String text = """
            Welcome to StandNote 2.0

            Hi %s,

            Your email is verified and your workspace is now active.

            1. Install the Chrome Extension for Google Meet capture.
            2. Upload audio/video recordings directly into your Meeting Vault.
            3. Access automated Whisper transcripts, Gemini summaries, decisions, and action items.

            Open your workspace: %s
            """.formatted(sanitizeText(displayName), dashboardUrl);

        return new RenderedEmail(subject, html, text);
    }

    public RenderedEmail renderInvitationEmail(
            String organizationName,
            String inviterName,
            String assignedRole,
            String rawToken,
            int expirationHours
    ) {
        String safeOrg = fallback(organizationName, "StandNote Workspace");
        String safeInviter = fallback(inviterName, "A teammate");
        String safeRole = fallback(assignedRole, "MEMBER");
        String acceptUrl = buildTrustedUrl("/invitations/accept?token=" + rawToken);

        List<DetailRow> details = List.of(
                new DetailRow("Workspace", safeOrg),
                new DetailRow("Invited By", safeInviter),
                new DetailRow("Assigned Role", safeRole),
                new DetailRow("Link Validity", expirationHours + " hours")
        );

        String bodyHtml = """
            <p class="sn-text" style="margin:0 0 16px 0;font-size:15px;line-height:1.65;color:#475467;">
              <strong>%s</strong> has invited you to collaborate inside <strong>%s</strong> on StandNote 2.0.
            </p>
            %s
            %s
            <p class="sn-muted" style="margin:20px 0 0 0;font-size:12px;line-height:1.65;color:#667085;">
              • Existing users: Sign in with this invited email address to accept.<br/>
              • New users: Create an account with this email address and verify it first.
            </p>
            %s
            """.formatted(
                escape(safeInviter),
                escape(safeOrg),
                renderKeyValueTable(details),
                renderPrimaryButton("Accept Workspace Invitation", acceptUrl),
                renderFallbackUrlBlock(acceptUrl)
        );

        String subject = sanitizeHeader("You're invited to join " + safeOrg + " on StandNote");
        String preheader = sanitizeText(safeInviter + " invited you to join " + safeOrg + " as " + safeRole + ".");
        String html = wrapInBrandLayout(
                preheader,
                BrandBadge.primary("Team Invitation"),
                "Join " + escape(safeOrg),
                bodyHtml
        );

        String text = """
            StandNote 2.0 — Workspace Invitation

            %s has invited you to join %s as %s on StandNote.

            Accept your invitation here (expires in %d hours):
            %s

            - Existing users: Sign in with this invited email address to accept.
            - New users: Sign up with this invited email address and verify your email first.
            """.formatted(
                sanitizeText(safeInviter),
                sanitizeText(safeOrg),
                sanitizeText(safeRole),
                expirationHours,
                acceptUrl
        );

        return new RenderedEmail(subject, html, text);
    }

    public RenderedEmail renderBillingEmail(EmailType emailType, JsonNode payload) {
        String displayName = fallbackName(payload.path("fullName").asText("there"));
        String subject = fallback(payload.path("subject").asText("StandNote Billing Update"), "StandNote Billing Update");
        String bodyText = payload.path("bodyText").asText("");
        String planName = payload.path("planName").asText("");
        String amountStr = payload.path("amount").asText("");
        String reference = payload.path("paymentReference").asText("");
        String nextBillingAt = payload.path("nextBillingAt").asText("");
        String endsAt = payload.path("endsAt").asText("");
        String reason = payload.path("reason").asText("");
        int thresholdPct = payload.path("thresholdPct").asInt(0);

        String billingUrl = buildTrustedUrl("/settings/billing");
        String plansUrl = buildTrustedUrl("/pricing");

        BrandBadge badge;
        String heading;
        String ctaLabel = "Manage Billing";
        String ctaUrl = billingUrl;

        switch (emailType) {
            case BILLING_SUBSCRIPTION_ACTIVATED -> {
                badge = BrandBadge.success("Subscription Activated");
                heading = !planName.isBlank() ? "Welcome to " + escape(planName) : "Subscription Activated";
            }
            case BILLING_PAYMENT_SUCCESS -> {
                badge = BrandBadge.success("Payment Receipt");
                heading = !amountStr.isBlank() ? "Payment Received (" + escape(amountStr) + ")" : "Payment Successful";
            }
            case BILLING_PAYMENT_FAILED -> {
                badge = BrandBadge.danger("Action Required");
                heading = "Payment Attention Needed";
                ctaLabel = "Update Payment Method";
            }
            case BILLING_SUBSCRIPTION_CANCELLED, BILLING_SUBSCRIPTION_EXPIRED -> {
                badge = BrandBadge.warning("Subscription Update");
                heading = emailType == EmailType.BILLING_SUBSCRIPTION_CANCELLED
                        ? "AutoPay Cancelled"
                        : "Subscription Expired";
                ctaLabel = "View Plans & Billing";
                ctaUrl = plansUrl;
            }
            case BILLING_STORAGE_WARNING -> {
                badge = thresholdPct >= 95 ? BrandBadge.danger("Storage Alert") : BrandBadge.warning("Storage Alert");
                heading = thresholdPct > 0
                        ? "Workspace Storage at " + thresholdPct + "%%"
                        : "Storage Quota Alert";
                ctaLabel = "Manage Storage & Plans";
            }
            default -> {
                badge = BrandBadge.primary("Billing Update");
                heading = escape(subject);
            }
        }

        List<DetailRow> rows = new ArrayList<>();
        if (!planName.isBlank()) rows.add(new DetailRow("Plan", planName));
        if (!amountStr.isBlank()) rows.add(new DetailRow("Amount", amountStr));
        if (!reference.isBlank()) rows.add(new DetailRow("Payment Reference", reference));
        if (!nextBillingAt.isBlank()) rows.add(new DetailRow("Next Renewal Date", nextBillingAt));
        if (!endsAt.isBlank()) rows.add(new DetailRow("Access Active Until", endsAt));
        if (!reason.isBlank()) rows.add(new DetailRow("Details", reason));

        String storageMeterHtml = "";
        if (emailType == EmailType.BILLING_STORAGE_WARNING && thresholdPct > 0) {
            int clamped = Math.max(0, Math.min(100, thresholdPct));
            String barColor = clamped >= 95 ? "#DC2626" : clamped >= 85 ? "#D97706" : "#0084FF";
            storageMeterHtml = """
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="margin:18px 0;">
                  <tr>
                    <td>
                      <div class="sn-muted" style="font-size:12px;font-weight:600;color:#475467;margin-bottom:6px;">
                        Cloud Audio Storage Used: %d%%
                      </div>
                      <div style="width:100%%;height:10px;background-color:#E2E8F0;border-radius:999px;overflow:hidden;">
                        <div style="width:%d%%;height:10px;background-color:%s;border-radius:999px;"></div>
                      </div>
                    </td>
                  </tr>
                </table>
                """.formatted(clamped, clamped, barColor);
        }

        String detailsHtml = rows.isEmpty() ? "" : renderKeyValueTable(rows);
        String bodyHtml = """
            <p class="sn-text" style="margin:0 0 14px 0;font-size:15px;line-height:1.65;color:#475467;">
              Hi %s,
            </p>
            <p class="sn-text" style="margin:0 0 14px 0;font-size:15px;line-height:1.65;color:#475467;">
              %s
            </p>
            %s
            %s
            %s
            %s
            """.formatted(
                escape(displayName),
                escape(bodyText),
                storageMeterHtml,
                detailsHtml,
                renderPrimaryButton(ctaLabel, ctaUrl),
                renderFallbackUrlBlock(ctaUrl)
        );

        String preheader = sanitizeText(bodyText);
        String html = wrapInBrandLayout(preheader, badge, heading, bodyHtml);
        String text = String.format("Hi %s,%n%n%s%n%nManage billing: %s%n",
                sanitizeText(displayName), sanitizeText(bodyText), ctaUrl);

        return new RenderedEmail(sanitizeHeader(subject), html, text);
    }

    public RenderedEmail renderMeetingNotesReadyEmail(
            String fullName,
            String organizationName,
            String meetingId,
            String meetingTitle
    ) {
        String displayName = fallbackName(fullName);
        String safeTitle = fallback(meetingTitle, "Your recent meeting");
        String safeOrg = fallback(organizationName, "StandNote Workspace");
        String meetingUrl = buildTrustedUrl("/app/meetings/" + meetingId);

        List<DetailRow> details = List.of(
                new DetailRow("Meeting", safeTitle),
                new DetailRow("Workspace", safeOrg),
                new DetailRow("Generated Artifacts", "Transcript, Summary, Decisions & Action Items")
        );

        String bodyHtml = """
            <p class="sn-text" style="margin:0 0 14px 0;font-size:15px;line-height:1.65;color:#475467;">
              Hi %s,
            </p>
            <p class="sn-text" style="margin:0 0 14px 0;font-size:15px;line-height:1.65;color:#475467;">
              Your recording has finished transcription and AI synthesis. Your complete meeting notes, key decisions, and action items are now ready to review securely inside StandNote.
            </p>
            %s
            %s
            <p class="sn-muted" style="margin:18px 0 0 0;font-size:12px;line-height:1.6;color:#667085;">
              For workspace privacy, full transcripts and recordings remain accessible only inside your authenticated StandNote workspace.
            </p>
            %s
            """.formatted(
                escape(displayName),
                renderKeyValueTable(details),
                renderPrimaryButton("View Meeting Notes", meetingUrl),
                renderFallbackUrlBlock(meetingUrl)
        );

        String subject = sanitizeHeader("Meeting notes ready: " + safeTitle);
        String preheader = sanitizeText("AI transcript, summary, decisions, and action items are ready for " + safeTitle + ".");
        String html = wrapInBrandLayout(
                preheader,
                BrandBadge.success("AI Pipeline Complete"),
                "Your meeting notes are ready",
                bodyHtml
        );

        String text = """
            StandNote 2.0 — Meeting Notes Ready

            Hi %s,

            AI notes, decisions, and action items for "%s" (%s) are ready.

            View your meeting report:
            %s
            """.formatted(
                sanitizeText(displayName),
                sanitizeText(safeTitle),
                sanitizeText(safeOrg),
                meetingUrl
        );

        return new RenderedEmail(subject, html, text);
    }

    private String wrapInBrandLayout(
            String preheader,
            BrandBadge badge,
            String headingHtml,
            String bodyHtml
    ) {
        String safePreheader = escape(preheader != null ? preheader : "");
        String appUrl = escape(buildTrustedUrl("/"));
        String billingUrl = escape(buildTrustedUrl("/settings/billing"));

        return """
            <!DOCTYPE html>
            <html lang="en" xmlns="http://www.w3.org/1999/xhtml">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <meta name="color-scheme" content="light dark" />
              <meta name="supported-color-schemes" content="light dark" />
              <style>
                @media (prefers-color-scheme: dark) {
                  body, .sn-bg { background-color: #0B101E !important; color: #F8FAFC !important; }
                  .sn-card { background-color: #111827 !important; border-color: #1F2937 !important; }
                  .sn-panel { background-color: #0F172A !important; border-color: #1E293B !important; }
                  .sn-title { color: #F8FAFC !important; }
                  .sn-text { color: #CBD5E1 !important; }
                  .sn-muted { color: #94A3B8 !important; }
                  .sn-divider { border-color: #1F2937 !important; }
                }
              </style>
            </head>
            <body class="sn-bg" style="margin:0;padding:0;background-color:#F7FAFF;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#171B2B;-webkit-font-smoothing:antialiased;">
              <div style="display:none;font-size:1px;line-height:1px;max-height:0;max-width:0;opacity:0;overflow:hidden;mso-hide:all;">
                %s
              </div>
              <table role="presentation" class="sn-bg" width="100%%" cellpadding="0" cellspacing="0" border="0" style="background-color:#F7FAFF;padding:28px 14px;">
                <tr>
                  <td align="center">
                    <table role="presentation" class="sn-card" width="100%%" cellpadding="0" cellspacing="0" border="0" style="max-width:600px;background-color:#FFFFFF;border-radius:18px;border:1px solid #E2E8F0;overflow:hidden;box-shadow:0 10px 30px rgba(0,132,255,0.06);">
                      <tr>
                        <td style="height:4px;background:linear-gradient(90deg,#0084FF 0%%,#319AFF 55%%,#60B1FF 100%%);background-color:#0084FF;font-size:0;line-height:0;">&nbsp;</td>
                      </tr>
                      <tr>
                        <td style="padding:28px 28px 18px 28px;">
                          <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0">
                            <tr>
                              <td align="left" style="vertical-align:middle;">
                                <span style="display:inline-block;vertical-align:middle;width:28px;height:28px;border-radius:8px;background-color:#0084FF;color:#FFFFFF;font-weight:800;font-size:14px;line-height:28px;text-align:center;">S</span>
                                <span class="sn-title" style="display:inline-block;vertical-align:middle;margin-left:8px;font-size:17px;font-weight:700;letter-spacing:-0.3px;color:#171B2B;">StandNote</span>
                                <span style="display:inline-block;vertical-align:middle;margin-left:6px;padding:2px 7px;border-radius:999px;background-color:#EAF3FF;border:1px solid #BFDFFF;color:#0084FF;font-size:10px;font-weight:700;">2.0</span>
                              </td>
                              <td align="right" style="vertical-align:middle;">
                                <span style="display:inline-block;padding:4px 10px;border-radius:999px;background-color:%s;color:%s;border:1px solid %s;font-size:11px;font-weight:700;letter-spacing:0.2px;white-space:nowrap;">
                                  %s
                                </span>
                              </td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:4px 28px 28px 28px;">
                          <h1 class="sn-title" style="margin:0 0 18px 0;font-size:24px;line-height:1.25;font-weight:700;letter-spacing:-0.4px;color:#171B2B;">
                            %s
                          </h1>
                          %s
                        </td>
                      </tr>
                      <tr>
                        <td class="sn-divider sn-panel" style="padding:18px 28px;background-color:#F7FAFF;border-top:1px solid #E2E8F0;">
                          <p class="sn-muted" style="margin:0 0 6px 0;font-size:12px;line-height:1.5;color:#667085;">
                            Sent by <strong>StandNote 2.0</strong> — AI-powered meeting intelligence platform.
                          </p>
                          <p class="sn-muted" style="margin:0;font-size:11px;line-height:1.5;color:#667085;">
                            <a href="%s" style="color:#0084FF;text-decoration:none;font-weight:600;">Open StandNote</a>
                            &nbsp;&middot;&nbsp;
                            <a href="%s" style="color:#0084FF;text-decoration:none;font-weight:600;">Billing &amp; Quotas</a>
                          </p>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(
                safePreheader,
                badge.bgHex(),
                badge.textHex(),
                badge.borderHex(),
                escape(badge.label()),
                headingHtml,
                bodyHtml,
                appUrl,
                billingUrl
        );
    }

    private String renderPrimaryButton(String label, String url) {
        return """
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="margin:24px 0 8px 0;">
              <tr>
                <td align="center">
                  <a href="%s" style="display:inline-block;background-color:#0084FF;color:#FFFFFF;text-decoration:none;font-size:14px;font-weight:600;line-height:1;padding:14px 28px;border-radius:12px;border:1px solid #0074E0;">
                    %s
                  </a>
                </td>
              </tr>
            </table>
            """.formatted(escape(url), escape(label));
    }

    private String renderKeyValueTable(List<DetailRow> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("""
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" class="sn-panel" style="margin:18px 0;background-color:#F7FAFF;border:1px solid #DCE8FF;border-radius:12px;">
            """);
        for (int i = 0; i < rows.size(); i++) {
            DetailRow row = rows.get(i);
            String borderBottom = i < rows.size() - 1 ? "border-bottom:1px solid #E2E8F0;" : "";
            sb.append("""
                <tr>
                  <td class="sn-muted sn-divider" style="padding:10px 16px;font-size:12px;font-weight:600;color:#667085;%s">%s</td>
                  <td class="sn-title sn-divider" align="right" style="padding:10px 16px;font-size:13px;font-weight:600;color:#171B2B;%s">%s</td>
                </tr>
                """.formatted(borderBottom, escape(row.label()), borderBottom, escape(row.value())));
        }
        sb.append("</table>");
        return sb.toString();
    }

    private String renderFallbackUrlBlock(String url) {
        return """
            <p class="sn-muted" style="margin:14px 0 0 0;font-size:11px;line-height:1.55;color:#667085;">
              If the button does not work, copy and paste this link into your browser:<br/>
              <a href="%s" style="color:#0084FF;word-break:break-all;text-decoration:underline;">%s</a>
            </p>
            """.formatted(escape(url), escape(url));
    }

    private String buildTrustedUrl(String pathAndQuery) {
        String base = frontendUrl != null ? frontendUrl.trim().replaceAll("/+$", "") : "http://localhost:3000";
        return base + pathAndQuery;
    }

    private static String fallbackName(String fullName) {
        return fullName != null && !fullName.isBlank() ? fullName.trim() : "there";
    }

    private static String fallback(String value, String defaultValue) {
        return value != null && !value.isBlank() ? value.trim() : defaultValue;
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value != null ? value : "");
    }

    private static String sanitizeHeader(String value) {
        return value == null ? "" : value.replaceAll("[\\r\\n]", " ").trim();
    }

    private static String sanitizeText(String value) {
        return value == null ? "" : value.replaceAll("[\\r\\n]", " ").trim();
    }
}
