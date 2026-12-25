package org.BrainWaze.notification.config;

import lombok.extern.slf4j.Slf4j;

import org.apache.kafka.common.TopicPartition;

import org.BrainWaze.notification.event.exceptions.InvalidNotificationEventException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;

import org.springframework.util.backoff.ExponentialBackOff;

@Configuration
@Slf4j
public class KafkaConsumerConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<Object, Object> kafkaTemplate
    ) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) -> {

                            String deadLetterTopic =
                                    record.topic() + ".DLT";

                            log.error(
                                    "Kafka event failed permanently. Topic: {}, Partition: {}, Offset: {}",
                                    record.topic(),
                                    record.partition(),
                                    record.offset(),
                                    exception
                            );

                            return new TopicPartition(
                                    deadLetterTopic,
                                    record.partition()
                            );
                        }
                );

        ExponentialBackOff backOff = new ExponentialBackOff();

        backOff.setInitialInterval(1000L);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(10000L);

        // 3 retries after the initial processing attempt
        backOff.setMaxAttempts(3);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(
                        recoverer,
                        backOff
                );

        errorHandler.addNotRetryableExceptions(
                InvalidNotificationEventException.class
        );

        return errorHandler;
    }
}