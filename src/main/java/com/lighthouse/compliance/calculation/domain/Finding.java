package com.lighthouse.compliance.calculation.domain;

public record Finding(FindingCode code, SubjectType subjectType, String subjectId, String detail) {

    public static Finding person(FindingCode code, String personKey, String detail) {
        return new Finding(code, SubjectType.PERSON, personKey, detail);
    }
}
