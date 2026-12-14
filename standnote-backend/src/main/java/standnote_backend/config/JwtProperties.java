package standnote_backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "security.jwt")
@Getter
@Setter
public class JwtProperties {

    /**
     * Secret key for HMAC-SHA256 signing. Must be at least 256 bits (32 bytes).
     */
    private String secret = "standnote-jwt-super-secret-key-that-is-at-least-256-bits-long-for-hmac-sha256";

    /**
     * JWT issuer identifier claim.
     */
    private String issuer = "standnote";

    /**
     * Access token lifetime in milliseconds. Default is 15 minutes (900,000 ms).
     */
    private long accessTokenExpiration = 900000;

    /**
     * Refresh token lifetime in milliseconds. Default is 7 days (604,800,000 ms).
     */
    private long refreshTokenExpiration = 604800000;
}

