package standnote_backend.storage.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import standnote_backend.storage.provider.CloudflareR2StorageProvider;
import standnote_backend.storage.provider.LocalStorageProvider;
import standnote_backend.storage.provider.ObjectStorageProvider;

import java.net.URI;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class R2StorageConfig {

    private final StorageProperties properties;

    @Bean
    public ObjectStorageProvider objectStorageProvider() {
        String endpoint = properties.getEndpoint();
        String accessKey = properties.getAccessKey();
        String secretKey = properties.getSecretKey();

        if (endpoint != null && !endpoint.isBlank() && accessKey != null && !accessKey.isBlank() && secretKey != null && !secretKey.isBlank()) {
            log.info("Configuring Cloudflare R2 S3-compatible client with endpoint: {}", endpoint);

            AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, secretKey);
            StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(credentials);
            Region region = Region.of(properties.getRegion() != null ? properties.getRegion() : "auto");

            S3Client s3Client = S3Client.builder()
                    .endpointOverride(URI.create(endpoint))
                    .credentialsProvider(credentialsProvider)
                    .region(region)
                    .serviceConfiguration(S3Configuration.builder()
                            .pathStyleAccessEnabled(true)
                            .build())
                    .build();

            S3Presigner s3Presigner = S3Presigner.builder()
                    .endpointOverride(URI.create(endpoint))
                    .credentialsProvider(credentialsProvider)
                    .region(region)
                    .serviceConfiguration(S3Configuration.builder()
                            .pathStyleAccessEnabled(true)
                            .build())
                    .build();

            return new CloudflareR2StorageProvider(s3Client, s3Presigner);
        } else {
            log.warn("Cloudflare R2 storage credentials (R2_ENDPOINT, R2_ACCESS_KEY, R2_SECRET_KEY) are not set. Falling back to secure local storage provider.");
            return new LocalStorageProvider();
        }
    }
}

