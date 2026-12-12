package com.lighthouse.compliance.platform.messaging;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EventRetryPublisher {

    private static final Duration CONFIRM_TIMEOUT = Duration.ofSeconds(5);

    private final RabbitTemplate rabbit;

    public void publish(Message message) {
        rabbit.invoke(operations -> {
            operations.send("", MessagingNames.LEARNING_EVENTS_RETRY_QUEUE, message);
            operations.waitForConfirmsOrDie(CONFIRM_TIMEOUT.toMillis());
            return null;
        });
    }
}
