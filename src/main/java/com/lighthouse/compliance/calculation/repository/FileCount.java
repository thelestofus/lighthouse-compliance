package com.lighthouse.compliance.calculation.repository;

import java.util.UUID;

public interface FileCount {

    UUID getFileId();

    long getTotal();
}
