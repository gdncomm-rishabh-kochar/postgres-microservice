package com.gdn.postgres.service.storage;

import com.gdn.postgres.config.TencentCosConfig;
import com.gdn.postgres.exception.ImageUploadException;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.exception.CosServiceException;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "tencent")
@RequiredArgsConstructor
@Slf4j
public class TencentCosStorageService implements StorageService {

    private final COSClient cosClient;
    private final TencentCosConfig config;

    @Override
    public String upload(MultipartFile file, String folder) {
        String key = folder + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();

        try {
            log.info("Uploading file to Tencent COS: bucket={}, region={}, key={}, size={}, contentType={}",
                    config.getBucketName(), config.getRegion(), key, file.getSize(), file.getContentType());

            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());

            PutObjectRequest putRequest = new PutObjectRequest(
                    config.getBucketName(), key, file.getInputStream(), metadata);
            cosClient.putObject(putRequest);
            log.info("Successfully uploaded file to Tencent COS: bucket={}, key={}",
                    config.getBucketName(), key);
        } catch (CosServiceException e) {
            log.error(
                    "Tencent COS rejected upload: bucket={}, region={}, key={}, statusCode={}, errorCode={}, requestId={}, message={}",
                    config.getBucketName(),
                    config.getRegion(),
                    key,
                    e.getStatusCode(),
                    e.getErrorCode(),
                    e.getRequestId(),
                    e.getMessage(),
                    e);
            throw new ImageUploadException("Failed to upload image to Tencent COS: " + e.getMessage(), e);
        } catch (CosClientException e) {
            log.error("Tencent COS client error during upload: bucket={}, region={}, key={}, message={}",
                    config.getBucketName(), config.getRegion(), key, e.getMessage(), e);
            throw new ImageUploadException("Failed to upload image to Tencent COS: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error while uploading to Tencent COS: bucket={}, region={}, key={}",
                    config.getBucketName(), config.getRegion(), key, e);
            throw new ImageUploadException("Failed to upload image to Tencent COS: " + e.getMessage(), e);
        }

        return String.format("https://%s.cos.%s.myqcloud.com/%s",
                config.getBucketName(), config.getRegion(), key);
    }

    @Override
    public void delete(String fileUrl) {
        try {
            String prefix = String.format("https://%s.cos.%s.myqcloud.com/",
                    config.getBucketName(), config.getRegion());
            if (!fileUrl.startsWith(prefix)) {
                log.warn("Cannot delete non-Tencent COS URL: {}", fileUrl);
                return;
            }
            String key = fileUrl.substring(prefix.length());
            cosClient.deleteObject(config.getBucketName(), key);
        } catch (Exception e) {
            log.error("Failed to delete image from Tencent COS: {}", fileUrl, e);
        }
    }
}
