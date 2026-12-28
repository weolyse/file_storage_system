package dev.a2.file_storage_system.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

@Configuration(proxyBeanMethods = false)
public class StorageConfiguration {
    @Bean(destroyMethod = "close")
    MinioClient minioClient(@Value("${app.storage.endpoint}") String endpoint,
                            @Value("${app.storage.region}") String region,
                            @Value("${app.storage.access-key}") String accessKey,
                            @Value("${app.storage.secret-key}") String secretKey) {
        Assert.hasText(accessKey, "MinIO access key is required");
        Assert.hasText(secretKey, "MinIO secret key is required");
        var client = MinioClient.builder()
                .endpoint(endpoint)
                .region(region)
                .credentials(accessKey, secretKey)
                .build();
        client.setTimeout(3_000, 30_000, 30_000);
        return client;
    }
}
