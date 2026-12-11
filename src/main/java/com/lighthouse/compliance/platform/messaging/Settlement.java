package com.lighthouse.compliance.platform.messaging;

public enum Settlement {
    ACKNOWLEDGE,
    REQUEUE,
    RETRY_LATER,
    DEAD_LETTER
}
