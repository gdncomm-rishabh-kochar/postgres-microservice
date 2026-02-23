package com.gdn.postgres.service.storage;

import com.gdn.postgres.config.GcpStorageConfig;
import com.gdn.postgres.exception.ImageUploadException;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "gcp")
@RequiredArgsConstructor
@Slf4j
public class GcpStorageService implements StorageService {

    private final Storage storage;
    private final GcpStorageConfig config;

    @Override
    public String upload(MultipartFile file, String folder) {
        String objectName = folder + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();

        BlobId blobId = BlobId.of(config.getBucketName(), objectName);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                .setContentType(file.getContentType())
                .build();

        try {
            storage.create(blobInfo, file.getBytes());
        } catch (Exception e) {
            throw new ImageUploadException("Failed to upload image to GCP: " + e.getMessage(), e);
        }

        return String.format("https://storage.googleapis.com/%s/%s",
                config.getBucketName(), objectName);
    }

    @Override
    public void delete(String fileUrl) {
        try {
            String prefix = String.format("https://storage.googleapis.com/%s/", config.getBucketName());
            if (!fileUrl.startsWith(prefix)) {
                log.warn("Cannot delete non-GCP URL: {}", fileUrl);
                return;
            }
            String objectName = fileUrl.substring(prefix.length());
            BlobId blobId = BlobId.of(config.getBucketName(), objectName);
            boolean deleted = storage.delete(blobId);
            if (!deleted) {
                log.warn("GCP object not found for deletion: {}", objectName);
            }
        } catch (Exception e) {
            log.error("Failed to delete image from GCP: {}", fileUrl, e);
        }
    }
}
