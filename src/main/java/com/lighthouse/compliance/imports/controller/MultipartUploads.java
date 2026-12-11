package com.lighthouse.compliance.imports.controller;

import com.lighthouse.compliance.imports.domain.UploadedFile;
import com.lighthouse.compliance.platform.web.ApiException;
import java.io.IOException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
final class MultipartUploads {

    private static final int MAX_NAME_LENGTH = 255;
    private static final String UNNAMED = "unnamed";

    private MultipartUploads() {
    }

    static List<UploadedFile> toUploadedFiles(List<MultipartFile> parts) {
        return parts.stream().map(MultipartUploads::toUploadedFile).toList();
    }

    static String sanitizeName(String originalName) {
        String name = originalName == null ? "" : originalName;
        String baseName = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        String cleaned = baseName.chars()
                .filter(character -> !Character.isISOControl(character))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString()
                .strip();
        String truncated = cleaned.length() > MAX_NAME_LENGTH ? cleaned.substring(0, MAX_NAME_LENGTH) : cleaned;
        return truncated.isBlank() ? UNNAMED : truncated;
    }

    private static UploadedFile toUploadedFile(MultipartFile part) {
        try {
            return new UploadedFile(sanitizeName(part.getOriginalFilename()), part.getBytes());
        } catch (IOException exception) {
            log.atWarn()
                    .addKeyValue("operation", "import.start")
                    .addKeyValue("outcome", "rejected")
                    .addKeyValue("reason", "unreadable_upload")
                    .addKeyValue("errorClass", exception.getClass().getSimpleName())
                    .log("import.batch.rejected");
            throw ApiException.badRequest("The upload could not be read.");
        }
    }
}
