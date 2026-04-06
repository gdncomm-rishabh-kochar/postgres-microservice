package com.gdn.postgres.config;

import com.qcloud.cos.auth.BasicSessionCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.auth.COSCredentialsProvider;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.sts.v20180813.StsClient;
import com.tencentcloudapi.sts.v20180813.models.AssumeRoleRequest;
import com.tencentcloudapi.sts.v20180813.models.AssumeRoleResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;

@Slf4j
@RequiredArgsConstructor
public class TencentOidcCredentialProvider implements COSCredentialsProvider {

    private final String secretId;
    private final String secretKey;
    private final String roleArn;
    private final String roleSessionName;
    private final String region;
    private final long durationSeconds;

    // Refresh credentials if they expire in less than 5 minutes.
    private static final long REFRESH_THRESHOLD_SECONDS = 300;

    private volatile BasicSessionCredentials cachedCredentials;
    private volatile Instant expirationTime;

    private StsClient stsClient;

    @Override
    public COSCredentials getCredentials() {
        if (needsRefresh()) {
            synchronized (this) {
                if (needsRefresh()) {
                    refreshCredentials();
                }
            }
        }
        return cachedCredentials;
    }

    @Override
    public void refresh() {
        synchronized (this) {
            refreshCredentials();
        }
    }

    private boolean needsRefresh() {
        return cachedCredentials == null || expirationTime == null
                || Instant.now().plusSeconds(REFRESH_THRESHOLD_SECONDS).isAfter(expirationTime);
    }

    protected StsClient getStsClient() {
        if (this.stsClient == null) {
            this.stsClient = new StsClient(new Credential(secretId, secretKey), region);
        }
        return this.stsClient;
    }

    // visible for testing
    protected void setStsClient(StsClient stsClient) {
        this.stsClient = stsClient;
    }

    private void refreshCredentials() {
        try {
            log.info("Refreshing Tencent COS credentials via STS AssumeRole");

            StsClient client = getStsClient();
            AssumeRoleRequest request = new AssumeRoleRequest();
            request.setRoleArn(roleArn);
            request.setRoleSessionName(roleSessionName);
            request.setDurationSeconds(durationSeconds);

            AssumeRoleResponse response = client.AssumeRole(request);
            this.cachedCredentials = new BasicSessionCredentials(
                    response.getCredentials().getTmpSecretId(),
                    response.getCredentials().getTmpSecretKey(),
                    response.getCredentials().getToken());
            this.expirationTime = Instant.ofEpochSecond(response.getExpiredTime());

            log.info("Successfully refreshed Tencent COS credentials. Expires at: {}", this.expirationTime);
        } catch (Exception e) {
            log.error("Failed to refresh Tencent COS credentials via STS AssumeRole", e);
            throw new RuntimeException("Could not obtain COS credentials via STS AssumeRole", e);
        }
    }
}