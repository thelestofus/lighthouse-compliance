package com.lighthouse.compliance.ifcam.domain;

public record FieldChange(String externalId, ChangeAction action, String field, String before, String after, String cause) {

    public static final String ALL_FIELDS = "*";
}
