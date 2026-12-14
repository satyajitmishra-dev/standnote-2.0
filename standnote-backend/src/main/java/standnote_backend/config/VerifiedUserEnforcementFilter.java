package standnote_backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.repository.UserRepository;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Enforces authoritative email_verified and ACTIVE account status on every
 * authenticated API request so previously issued JWTs cannot bypass verification.
 */
@RequiredArgsConstructor
public class VerifiedUserEnforcementFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof Jwt jwt)) {
            filterChain.doFilter(request, response);
            return;
        }

        String uri = request.getRequestURI();
        if (uri != null && (uri.equals("/api/v1/auth/logout")
                || uri.startsWith("/api/v1/auth/verify-email/")
                || uri.equals("/api/v1/auth/resend-verification"))) {
            filterChain.doFilter(request, response);
            return;
        }

        UUID userId;
        try {
            userId = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException ex) {
            writeForbidden(response, "UNAUTHORIZED", "Invalid authentication subject", uri);
            return;
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            writeForbidden(response, "UNAUTHORIZED", "Account not found", uri);
            return;
        }
        if (!user.isEmailVerified()) {
            writeForbidden(response, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before signing in.", uri);
            return;
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            writeForbidden(response, "ACCOUNT_NOT_ACTIVE", "Account is not active", uri);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static void writeForbidden(
            HttpServletResponse response,
            String errorCode,
            String message,
            String path
    ) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(String.format(
                "{\"success\":false,\"status\":403,\"errorCode\":\"%s\",\"message\":\"%s\",\"timestamp\":\"%s\",\"path\":\"%s\"}",
                errorCode,
                message,
                LocalDateTime.now(),
                path != null ? path.replace("\\", "\\\\").replace("\"", "\\\"") : ""
        ));
    }
}
