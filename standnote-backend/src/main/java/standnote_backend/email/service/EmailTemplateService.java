package standnote_backend.email.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class EmailTemplateService {

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    public record RenderedEmail(String subject, String html, String text) {}

    public RenderedEmail renderVerificationEmail(
            String fullName,
            String otp,
            String rawToken,
            int otpExpirationMinutes,
            int linkExpirationMinutes
    ) {
        String safeName = escape(fullName != null && !fullName.isBlank() ? fullName : "there");
        String safeOtp = escape(otp);
        String verifyUrl = buildTrustedUrl("/verify-email?token=" + rawToken);
        String safeUrl = escape(verifyUrl);

        String subject = "Verify your StandNote email address";

        String html = """
            <!DOCTYPE html>
            <html lang="en">
            <body style="margin:0;padding:0;background-color:#F7FAFF;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#171B2B;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:32px 16px;">
                <tr>
                  <td align="center">
                    <table width="100%%" style="max-width:540px;background:#FFFFFF;border-radius:16px;border:1px solid #E2E8F0;padding:32px;">
                      <tr>
                        <td>
                          <div style="font-size:20px;font-weight:700;color:#0084FF;margin-bottom:16px;">StandNote 2.0</div>
                          <h1 style="font-size:20px;margin:0 0 12px 0;color:#171B2B;">Verify your email address</h1>
                          <p style="font-size:14px;line-height:1.6;color:#475467;margin:0 0 20px 0;">
                            Hi %s,<br/><br/>
                            Welcome to StandNote! Verify your email address to activate your account and start using AI-powered meeting intelligence.
                          </p>
                          <div style="background:#F7FAFF;border:1px solid #DCE8FF;border-radius:12px;padding:18px;text-align:center;margin:20px 0;">
                            <div style="font-size:11px;text-transform:uppercase;letter-spacing:1px;color:#667085;margin-bottom:6px;">Verification Code</div>
                            <div style="font-size:28px;font-weight:700;letter-spacing:6px;color:#171B2B;font-family:monospace;">%s</div>
                            <div style="font-size:12px;color:#667085;margin-top:8px;">Expires in %d minutes</div>
                          </div>
                          <div style="text-align:center;margin:24px 0;">
                            <a href="%s" style="display:inline-block;background:#0084FF;color:#FFFFFF;text-decoration:none;font-size:14px;font-weight:600;padding:12px 24px;border-radius:10px;">Verify Email</a>
                          </div>
                          <p style="font-size:12px;line-height:1.5;color:#667085;margin:16px 0 0 0;">
                            The verification button expires in %d minutes. If you did not create a StandNote account, you can safely ignore this email.
                          </p>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(safeName, safeOtp, otpExpirationMinutes, safeUrl, linkExpirationMinutes);

        String text = """
            StandNote 2.0 — Verify your email address

            Hi %s,

            Welcome to StandNote! Verify your email address to activate your account and start using AI-powered meeting intelligence.

            Your 6-digit verification code: %s (expires in %d minutes)

            Or open this verification link (expires in %d minutes):
            %s

            If you did not create a StandNote account, you can safely ignore this email.
            """.formatted(
                sanitizeText(fullName != null && !fullName.isBlank() ? fullName : "there"),
                sanitizeText(otp),
                otpExpirationMinutes,
                linkExpirationMinutes,
                verifyUrl
        );

        return new RenderedEmail(subject, html, text);
    }

    public RenderedEmail renderInvitationEmail(
            String organizationName,
            String inviterName,
            String assignedRole,
            String rawToken,
            int expirationHours
    ) {
        String safeOrg = escape(organizationName);
        String safeInviter = escape(inviterName);
        String safeRole = escape(assignedRole);
        String acceptUrl = buildTrustedUrl("/invitations/accept?token=" + rawToken);
        String safeUrl = escape(acceptUrl);

        String subject = sanitizeHeader("You've been invited to join " + organizationName + " on StandNote");

        String html = """
            <!DOCTYPE html>
            <html lang="en">
            <body style="margin:0;padding:0;background-color:#F7FAFF;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#171B2B;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:32px 16px;">
                <tr>
                  <td align="center">
                    <table width="100%%" style="max-width:540px;background:#FFFFFF;border-radius:16px;border:1px solid #E2E8F0;padding:32px;">
                      <tr>
                        <td>
                          <div style="font-size:20px;font-weight:700;color:#0084FF;margin-bottom:16px;">StandNote 2.0</div>
                          <h1 style="font-size:20px;margin:0 0 12px 0;color:#171B2B;">Workspace Invitation</h1>
                          <p style="font-size:14px;line-height:1.6;color:#475467;margin:0 0 20px 0;">
                            <strong>%s</strong> has invited you to join <strong>%s</strong> as a <strong>%s</strong> on StandNote.
                          </p>
                          <div style="text-align:center;margin:24px 0;">
                            <a href="%s" style="display:inline-block;background:#0084FF;color:#FFFFFF;text-decoration:none;font-size:14px;font-weight:600;padding:12px 24px;border-radius:10px;">Accept Invitation</a>
                          </div>
                          <p style="font-size:12px;line-height:1.6;color:#667085;margin:16px 0 0 0;">
                            This invitation expires in %d hours.<br/>
                            • If you already have a StandNote account with this email, sign in to accept.<br/>
                            • If you are new to StandNote, create an account using this invited email address and verify it first.
                          </p>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(safeInviter, safeOrg, safeRole, safeUrl, expirationHours);

        String text = """
            StandNote 2.0 — Workspace Invitation

            %s has invited you to join %s as a %s on StandNote.

            Accept your invitation here (expires in %d hours):
            %s

            - Existing users: sign in with this invited email address to accept.
            - New users: sign up with this invited email address and verify your email before accepting.
            """.formatted(
                sanitizeText(inviterName),
                sanitizeText(organizationName),
                sanitizeText(assignedRole),
                expirationHours,
                acceptUrl
        );

        return new RenderedEmail(subject, html, text);
    }

    public RenderedEmail renderBillingEmail(String fullName, String subject, String bodyText) {
        String safeName = escape(fullName != null && !fullName.isBlank() ? fullName : "there");
        String safeSubject = escape(subject != null && !subject.isBlank() ? subject : "StandNote Billing Update");
        String safeBody = escape(bodyText != null ? bodyText : "");
        String billingUrl = escape(buildTrustedUrl("/settings/billing"));

        String html = """
            <!DOCTYPE html>
            <html lang="en">
            <body style="margin:0;padding:0;background-color:#F7FAFF;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#171B2B;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:32px 16px;">
                <tr>
                  <td align="center">
                    <table width="100%%" style="max-width:540px;background:#FFFFFF;border-radius:16px;border:1px solid #E2E8F0;padding:32px;">
                      <tr>
                        <td>
                          <div style="font-size:20px;font-weight:700;color:#0084FF;margin-bottom:16px;">StandNote 2.0</div>
                          <h1 style="font-size:20px;margin:0 0 12px 0;color:#171B2B;">%s</h1>
                          <p style="font-size:14px;line-height:1.6;color:#475467;margin:0 0 24px 0;">
                            Hi %s,<br/><br/>
                            %s
                          </p>
                          <div style="text-align:center;margin:24px 0;">
                            <a href="%s" style="display:inline-block;background:#0084FF;color:#FFFFFF;text-decoration:none;font-size:14px;font-weight:600;padding:12px 24px;border-radius:10px;">Manage Billing</a>
                          </div>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(safeSubject, safeName, safeBody, billingUrl);

        String text = String.format("Hi %s,%n%n%s%n%nManage billing: %s%n",
                sanitizeText(fullName), sanitizeText(bodyText), billingUrl);
        return new RenderedEmail(sanitizeHeader(subject), html, text);
    }

    private String buildTrustedUrl(String pathAndQuery) {
        String base = frontendUrl != null ? frontendUrl.trim().replaceAll("/+$", "") : "http://localhost:3000";
        return base + pathAndQuery;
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
