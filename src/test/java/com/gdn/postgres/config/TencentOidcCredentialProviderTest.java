package com.gdn.postgres.config;

import com.qcloud.cos.auth.BasicSessionCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.tencentcloudapi.sts.v20180813.StsClient;
import com.tencentcloudapi.sts.v20180813.models.AssumeRoleRequest;
import com.tencentcloudapi.sts.v20180813.models.AssumeRoleResponse;
import com.tencentcloudapi.sts.v20180813.models.Credentials;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class TencentOidcCredentialProviderTest {

    @Test
    public void testGetCredentialsRefreshesBeforeExpiry() throws Exception {
        StsClient mockStsClient = mock(StsClient.class);
        AssumeRoleResponse firstResponse = new AssumeRoleResponse();
        Credentials firstCredentials = new Credentials();
        firstCredentials.setTmpSecretId("mockSecretId-1");
        firstCredentials.setTmpSecretKey("mockSecretKey-1");
        firstCredentials.setToken("mockSessionToken-1");
        firstResponse.setCredentials(firstCredentials);
        firstResponse.setExpiredTime(Instant.now().plusSeconds(60).getEpochSecond());

        AssumeRoleResponse secondResponse = new AssumeRoleResponse();
        Credentials secondCredentials = new Credentials();
        secondCredentials.setTmpSecretId("mockSecretId-2");
        secondCredentials.setTmpSecretKey("mockSecretKey-2");
        secondCredentials.setToken("mockSessionToken-2");
        secondResponse.setCredentials(secondCredentials);
        secondResponse.setExpiredTime(Instant.now().plusSeconds(3600).getEpochSecond());

        when(mockStsClient.AssumeRole(any(AssumeRoleRequest.class)))
                .thenReturn(firstResponse)
                .thenReturn(secondResponse);

        TencentOidcCredentialProvider provider = new TencentOidcCredentialProvider(
                "mockSecretId",
                "mockSecretKey",
                "qcs::cam::uin/200045883921:roleName/poc-cos-storage",
                "config-service-session",
                "ap-singapore",
                7200L
        );
        provider.setStsClient(mockStsClient);

        COSCredentials first = provider.getCredentials();
        COSCredentials refreshed = provider.getCredentials();

        assertNotNull(first);
        assertTrue(first instanceof BasicSessionCredentials);
        BasicSessionCredentials firstSessionCreds = (BasicSessionCredentials) first;
        assertEquals("mockSecretId-1", firstSessionCreds.getCOSAccessKeyId());
        assertEquals("mockSecretKey-1", firstSessionCreds.getCOSSecretKey());
        assertEquals("mockSessionToken-1", firstSessionCreds.getSessionToken());

        assertNotNull(refreshed);
        assertTrue(refreshed instanceof BasicSessionCredentials);
        BasicSessionCredentials refreshedSessionCreds = (BasicSessionCredentials) refreshed;
        assertEquals("mockSecretId-2", refreshedSessionCreds.getCOSAccessKeyId());
        assertEquals("mockSecretKey-2", refreshedSessionCreds.getCOSSecretKey());
        assertEquals("mockSessionToken-2", refreshedSessionCreds.getSessionToken());

        ArgumentCaptor<AssumeRoleRequest> reqCaptor = ArgumentCaptor.forClass(AssumeRoleRequest.class);
        verify(mockStsClient, times(2)).AssumeRole(reqCaptor.capture());

        assertEquals(2, reqCaptor.getAllValues().size());
        AssumeRoleRequest capturedReq = reqCaptor.getAllValues().get(0);
        assertEquals("qcs::cam::uin/200045883921:roleName/poc-cos-storage", capturedReq.getRoleArn());
        assertEquals("config-service-session", capturedReq.getRoleSessionName());
        assertEquals(7200L, capturedReq.getDurationSeconds());
    }
}
