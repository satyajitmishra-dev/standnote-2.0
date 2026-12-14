package standnote_backend.storage.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "storage.r2")
public class StorageProperties {

    private String endpoint = "";
    private String accessKey = "";
    private String secretKey = "";
    private String bucket = "standnote-audio";
    private String region = "auto";
    private int presignedUrlExpirationMinutes = 15;
    private long maxFileSizeBytes = 262144000L; // 250 MB
}

