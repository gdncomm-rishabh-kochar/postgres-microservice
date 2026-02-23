package com.gdn.postgres.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
public class GcpStorageConfig {

    @Value("${gcp.storage.bucket-name:}")
    private String bucketName;

    @Value("${gcp.storage.product-image.folder:products}")
    private String productImageFolder;

    public boolean isEnabled() {
        return bucketName != null && !bucketName.isBlank();
    }
}
