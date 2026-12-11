package com.lighthouse.compliance.ifcam.domain;

public record SyncException(String externalId, ExceptionCode code, String field, String detail) {
}
