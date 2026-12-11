package com.lighthouse.compliance.imports.domain;

public class FileRejectedException extends RuntimeException {

    private final String code;

    public FileRejectedException(String code, String detail) {
        super(detail);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
