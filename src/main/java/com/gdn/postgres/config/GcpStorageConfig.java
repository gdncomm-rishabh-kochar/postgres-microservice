package com.gdn.postgres.config;

import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "storage.provider", havingValue = "gcp")
@Getter
public class GcpStorageConfig {

    @Value("${gcp.storage.bucket-name}")
    private String bucketName;

    @Value("${gcp.storage.product-image.folder:products}")
    private String productImageFolder;

    @Bean
    public Storage gcpStorage() {
        return StorageOptions.getDefaultInstance().getService();
    }
}
