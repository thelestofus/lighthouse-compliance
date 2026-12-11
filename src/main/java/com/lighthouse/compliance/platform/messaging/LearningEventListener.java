package com.lighthouse.compliance.platform.messaging;

import com.rabbitmq.client.Channel;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LearningEventListener {

    private final EventConsumer consumer;
    private final EventRetryPublisher retries;

    @RabbitListener(queues = MessagingNames.LEARNING_EVENTS_QUEUE)
    void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        switch (consumer.consume(message, MessagingNames.LEARNING_EVENTS_QUEUE)) {
            case ACKNOWLEDGE -> channel.basicAck(deliveryTag, false);
            case RETRY_LATER -> {
                retries.publish(message);
                channel.basicAck(deliveryTag, false);
            }
            case REQUEUE -> channel.basicNack(deliveryTag, false, true);
            case DEAD_LETTER -> channel.basicNack(deliveryTag, false, false);
        }
    }
}
