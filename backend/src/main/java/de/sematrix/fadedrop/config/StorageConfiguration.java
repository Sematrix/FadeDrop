package de.sematrix.fadedrop.config;

import com.azure.core.util.HttpClientOptions;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobContainerClientBuilder;
import com.azure.storage.blob.BlobServiceVersion;
import com.azure.storage.common.policy.RequestRetryOptions;
import com.azure.storage.common.policy.RetryPolicyType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class StorageConfiguration {
    // A single-use open may need three storage calls before Nginx receives a response.
    private static final Duration IO_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration RETRY_DELAY = Duration.ofMillis(500);
    private static final RequestRetryOptions RETRIES = new RequestRetryOptions(
            RetryPolicyType.FIXED, 2, IO_TIMEOUT, RETRY_DELAY, RETRY_DELAY, null);

    @Value("${fadedrop.storage.connection-string}")
    private String connectionString;

    @Value("${fadedrop.storage.container-name}")
    private String containerName;

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public BlobContainerClient messages() {
        BlobContainerClient container = new BlobContainerClientBuilder()
                .connectionString(connectionString)
                .containerName(containerName)
                .serviceVersion(BlobServiceVersion.V2025_11_05)
                .clientOptions(new HttpClientOptions()
                        .setConnectTimeout(Duration.ofSeconds(2))
                        .setResponseTimeout(IO_TIMEOUT)
                        .setReadTimeout(IO_TIMEOUT)
                        .setWriteTimeout(IO_TIMEOUT))
                .retryOptions(RETRIES)
                .buildClient();

        container.createIfNotExists();

        if (container.getProperties().getBlobPublicAccess() != null) {
            throw new IllegalStateException("The message container must be private.");
        }
        return container;
    }
}
