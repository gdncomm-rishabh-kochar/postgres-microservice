package com.gdn.postgres.util;

import com.gdn.postgres.exception.InvalidImageException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

public final class ImageValidator {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private static final long MAX_SIZE_BYTES = 5 * 1024 * 1024; // 5 MB

    private ImageValidator() {
    }

    public static void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException("Image file must not be empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new InvalidImageException(
                    "Unsupported image type: " + contentType
                            + ". Allowed types: " + ALLOWED_CONTENT_TYPES);
        }

        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new InvalidImageException(
                    "Image size " + file.getSize() + " bytes exceeds the 5 MB limit");
        }
    }
}
