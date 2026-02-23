package com.gdn.postgres.service.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "none")
@Slf4j
public class NoOpStorageService implements StorageService {

    @Override
    public String upload(MultipartFile file, String folder) {
        log.warn("Storage provider is 'none' -- image upload is a no-op, returning placeholder URL");
        return "https://placeholder.local/" + folder + "/" + file.getOriginalFilename();
    }

    @Override
    public void delete(String fileUrl) {
        log.warn("Storage provider is 'none' -- image delete is a no-op for: {}", fileUrl);
    }
}
