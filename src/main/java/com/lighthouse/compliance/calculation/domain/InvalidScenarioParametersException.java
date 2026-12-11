package com.lighthouse.compliance.calculation.domain;

public class InvalidScenarioParametersException extends RuntimeException {

    public InvalidScenarioParametersException(String message) {
        super(message);
    }
}
