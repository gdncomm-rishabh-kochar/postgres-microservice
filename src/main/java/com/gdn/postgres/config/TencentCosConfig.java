package com.gdn.postgres.config;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.COSCredentialsProvider;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.region.Region;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "storage.provider", havingValue = "tencent")
@Getter
public class TencentCosConfig {

    @Value("${tencent.cos.sts.secret-id}")
    private String secretId;

    @Value("${tencent.cos.sts.secret-key}")
    private String secretKey;

    @Value("${tencent.cos.sts.role-arn}")
    private String roleArn;

    @Value("${tencent.cos.sts.role-session-name}")
    private String roleSessionName;

    @Value("${tencent.cos.sts.duration-seconds:3600}")
    private long durationSeconds;

    @Value("${tencent.cos.region}")
    private String region;

    @Value("${tencent.cos.sts-region}")
    private String stsRegion;

    @Value("${tencent.cos.bucket-name}")
    private String bucketName;

    @Value("${tencent.cos.product-image.folder:products}")
    private String productImageFolder;

    @Bean
    public COSCredentialsProvider cosCredentialsProvider() {
        return new TencentOidcCredentialProvider(
                secretId,
                secretKey,
                roleArn,
                roleSessionName,
                stsRegion,
                durationSeconds);
    }

    @Bean(destroyMethod = "shutdown")
    public COSClient cosClient(COSCredentialsProvider credentialsProvider) {
        ClientConfig clientConfig = new ClientConfig(new Region(region));
        clientConfig.setHttpProtocol(HttpProtocol.https);
        return new COSClient(credentialsProvider, clientConfig);
    }
}
