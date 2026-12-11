package com.lighthouse.compliance.platform.storage;

import com.lighthouse.compliance.imports.domain.Sha256;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DatabaseFileStorage implements FileStorage {

    private final StoredFileRepository files;
    private final Clock clock;

    @Override
    @Transactional
    public void put(String key, byte[] content, String contentType) {
        String sha256 = Sha256.hex(content);
        files.findById(key).ifPresentOrElse(
                existing -> existing.replace(content, contentType, sha256),
                () -> files.save(new StoredFile(key, content, contentType, sha256, clock.instant())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<byte[]> get(String key) {
        return files.findById(key).map(StoredFile::getContent);
    }
}
