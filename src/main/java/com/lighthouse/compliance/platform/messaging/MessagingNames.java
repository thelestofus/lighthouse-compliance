package com.lighthouse.compliance.platform.messaging;

public final class MessagingNames {

    public static final String PRODUCER = "compliance";
    public static final String EVENTS_EXCHANGE = "lighthouse.events";
    public static final String DEAD_LETTER_EXCHANGE = "lighthouse.dlx";
    public static final String LEARNING_EVENTS_QUEUE = "compliance.learning-events";
    public static final String LEARNING_EVENTS_DEAD_LETTER_QUEUE = "compliance.learning-events.dlq";
    public static final String LEARNING_EVENTS_RETRY_QUEUE = "compliance.learning-events.retry";
    public static final String LEARNING_EVENTS_BINDING = "learning.#";
    public static final String CORRELATION_HEADER = "x-correlation-id";
    public static final String DELIVERY_COUNT_HEADER = "x-delivery-count";
    public static final String ACQUIRED_COUNT_HEADER = "x-acquired-count";
    public static final int SCHEMA_VERSION = 1;

    private MessagingNames() {
    }
}
