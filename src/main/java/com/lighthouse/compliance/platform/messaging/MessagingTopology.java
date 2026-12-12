package com.lighthouse.compliance.platform.messaging;

import java.time.Duration;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MessagingTopology {

    @Bean
    TopicExchange eventsExchange() {
        return ExchangeBuilder.topicExchange(MessagingNames.EVENTS_EXCHANGE).durable(true).build();
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange(MessagingNames.DEAD_LETTER_EXCHANGE).durable(true).build();
    }

    @Bean
    Queue learningEventsQueue() {
        return QueueBuilder.durable(MessagingNames.LEARNING_EVENTS_QUEUE)
                .quorum()
                .deadLetterExchange(MessagingNames.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(MessagingNames.LEARNING_EVENTS_DEAD_LETTER_QUEUE)
                .build();
    }

    @Bean
    Queue learningEventsDeadLetterQueue() {
        return QueueBuilder.durable(MessagingNames.LEARNING_EVENTS_DEAD_LETTER_QUEUE).quorum().build();
    }

    @Bean
    Queue learningEventsRetryQueue(@Value("${lighthouse.messaging.retry-delay:10s}") Duration retryDelay) {
        return QueueBuilder.durable(MessagingNames.LEARNING_EVENTS_RETRY_QUEUE)
                .quorum()
                .ttl((int) retryDelay.toMillis())
                .deadLetterExchange("")
                .deadLetterRoutingKey(MessagingNames.LEARNING_EVENTS_QUEUE)
                .build();
    }

    @Bean
    Binding learningEventsBinding() {
        return BindingBuilder.bind(learningEventsQueue()).to(eventsExchange()).with(MessagingNames.LEARNING_EVENTS_BINDING);
    }

    @Bean
    Binding learningEventsDeadLetterBinding() {
        return BindingBuilder.bind(learningEventsDeadLetterQueue()).to(deadLetterExchange())
                .with(MessagingNames.LEARNING_EVENTS_DEAD_LETTER_QUEUE);
    }
}
