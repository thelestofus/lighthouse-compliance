package com.lighthouse.compliance.imports.service;

import java.util.UUID;

public class ClaimLostException extends RuntimeException {

    public ClaimLostException(UUID batchId) {
        super("Import batch " + batchId + " is no longer claimed by this worker");
    }
}
