package standnote_backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Instance-local fixed-window rate limiter for authentication, upload, and AI endpoints.
 * Note: State is stored in-memory per JVM instance and resets on restart.
 */
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_BUCKETS = 10_000;

    private final RateLimitProperties properties;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    private record WindowCounter(long windowStartMs, AtomicInteger count) {}

    private record LimitRule(String bucketPrefix, int limitPerMinute, boolean preferUserIdentity) {}

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!properties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        LimitRule rule = resolveRule(request.getMethod(), request.getRequestURI());
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String identity = resolveIdentity(request, rule.preferUserIdentity());
        String key = rule.bucketPrefix() + ":" + identity;
        long now = System.currentTimeMillis();

        if (counters.size() > MAX_BUCKETS) {
            counters.entrySet().removeIf(e -> now - e.getValue().windowStartMs() >= WINDOW_MS);
        }

        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStartMs() >= WINDOW_MS) {
                return new WindowCounter(now, new AtomicInteger(1));
            }
            existing.count().incrementAndGet();
            return existing;
        });

        if (counter.count().get() > rule.limitPerMinute()) {
            long retryAfterSeconds = Math.max(1L, (WINDOW_MS - (now - counter.windowStartMs())) / 1000L);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(String.format(
                    "{\"success\":false,\"status\":429,\"errorCode\":\"RATE_LIMIT_EXCEEDED\",\"message\":\"Too many requests. Please slow down and try again later.\",\"timestamp\":\"%s\",\"path\":\"%s\"}",
                    LocalDateTime.now(),
                    escapeJson(request.getRequestURI())
            ));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private LimitRule resolveRule(String method, String uri) {
        if (!HttpMethod.POST.matches(method) || uri == null) {
            return null;
        }
        if (uri.equals("/api/v1/auth/login")
                || uri.equals("/api/v1/auth/register")
                || uri.equals("/api/v1/auth/refresh")
                || uri.equals("/api/v1/auth/verify-email/otp")
                || uri.equals("/api/v1/auth/verify-email/link")
                || uri.equals("/api/v1/auth/resend-verification")) {
            return new LimitRule("auth", properties.getAuthRequestsPerMinute(), false);
        }
        if (uri.equals("/api/v1/organizations")) {
            return new LimitRule("org-create", properties.getOrgCreateRequestsPerMinute(), true);
        }
        if (uri.matches("^/api/v1/organizations/[^/]+/invitations.*")
                || uri.matches("^/api/v1/invitations/(accept|decline|preview)$")) {
            return new LimitRule("invitations", properties.getOrgCreateRequestsPerMinute(), true);
        }
        if (uri.matches("^/api/v1/recordings/[^/]+/(upload|transcriptions)$")
                || uri.matches("^/api/v1/transcriptions/[^/]+/summaries$")
                || uri.matches("^/api/v1/summaries/[^/]+/regenerate$")
                || uri.matches("^/api/v1/meetings/[^/]+/action-items/extract$")) {
            return new LimitRule("ai-upload", properties.getAiAndUploadRequestsPerMinute(), true);
        }
        return null;
    }

    private String resolveIdentity(HttpServletRequest request, boolean preferUserIdentity) {
        if (preferUserIdentity) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getName() != null) {
                return "user:" + auth.getName();
            }
        }
        if (properties.isTrustForwardedHeaders()) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return "ip:" + forwarded.split(",")[0].trim();
            }
        }
        return "ip:" + request.getRemoteAddr();
    }

    private static String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
