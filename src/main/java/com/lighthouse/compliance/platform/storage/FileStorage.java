package com.lighthouse.compliance.platform.storage;

import java.util.Optional;

public interface FileStorage {

    void put(String key, byte[] content, String contentType);

    Optional<byte[]> get(String key);
}
