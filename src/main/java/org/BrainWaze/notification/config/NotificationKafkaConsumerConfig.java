package org.BrainWaze.notification.config;

import org.BrainWaze.notification.dto.*;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class NotificationKafkaConsumerConfig {

    private <T> ConsumerFactory<String, T> createConsumerFactory(KafkaProperties kafkaProperties, SslBundles sslBundles, Class<T> eventClass, String groupId) {
        Map<String, Object> properties = new HashMap<>(kafkaProperties.buildConsumerProperties(sslBundles));
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        properties.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        properties.put(JsonDeserializer.VALUE_DEFAULT_TYPE, eventClass.getName());
        properties.put(JsonDeserializer.TRUSTED_PACKAGES, "org.BrainWaze.notification.dto");
        properties.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaConsumerFactory<>(properties);
    }

    @Bean
    public ConsumerFactory<String, FinalMatchConfirmedEvent> finalMatchConsumerFactory(KafkaProperties kafkaProperties, SslBundles sslBundles) {
        return createConsumerFactory(kafkaProperties, sslBundles, FinalMatchConfirmedEvent.class, "knowrau-notification-final-match");
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, FinalMatchConfirmedEvent> finalMatchKafkaListenerContainerFactory(ConsumerFactory<String, FinalMatchConfirmedEvent> finalMatchConsumerFactory, DefaultErrorHandler kafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, FinalMatchConfirmedEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(finalMatchConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, RefundStatusUpdatedEvent> refundConsumerFactory(KafkaProperties kafkaProperties, SslBundles sslBundles) {
        return createConsumerFactory(kafkaProperties, sslBundles, RefundStatusUpdatedEvent.class, "knowrau-notification-refund");
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RefundStatusUpdatedEvent> refundKafkaListenerContainerFactory(ConsumerFactory<String, RefundStatusUpdatedEvent> refundConsumerFactory, DefaultErrorHandler kafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, RefundStatusUpdatedEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(refundConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, BookingCancelledEvent> bookingCancellationConsumerFactory(
            KafkaProperties kafkaProperties, SslBundles sslBundles) {
        return createConsumerFactory(kafkaProperties, sslBundles, BookingCancelledEvent.class, "knowrau-notification-cancellation");
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, BookingCancelledEvent> bookingCancellationKafkaListenerContainerFactory(ConsumerFactory<String, BookingCancelledEvent> bookingCancellationConsumerFactory, DefaultErrorHandler kafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, BookingCancelledEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(bookingCancellationConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);

        return factory;
    }

    @Bean
    public ConsumerFactory<String, PasswordResetEvent> passwordResetConsumerFactory(KafkaProperties kafkaProperties, SslBundles sslBundles) {

        return createConsumerFactory(kafkaProperties, sslBundles, PasswordResetEvent.class, "knowrau-notification-password-reset");
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, PasswordResetEvent> passwordResetKafkaListenerContainerFactory(
            ConsumerFactory<String, PasswordResetEvent> passwordResetConsumerFactory, DefaultErrorHandler kafkaErrorHandler) {

        ConcurrentKafkaListenerContainerFactory<String, PasswordResetEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(passwordResetConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);

        return factory;
    }

    @Bean
    public ConsumerFactory<String, PasswordResetCompletedEvent>
    passwordResetCompletedConsumerFactory(KafkaProperties kafkaProperties, SslBundles sslBundles) {
        return createConsumerFactory(kafkaProperties, sslBundles, PasswordResetCompletedEvent.class, "knowrau-notification-password-reset-completed");
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, PasswordResetCompletedEvent>
    passwordResetCompletedKafkaListenerContainerFactory(ConsumerFactory<String, PasswordResetCompletedEvent> passwordResetCompletedConsumerFactory, DefaultErrorHandler kafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, PasswordResetCompletedEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(passwordResetCompletedConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, LoginOtpEvent> loginOtpConsumerFactory(KafkaProperties kafkaProperties, SslBundles sslBundles) {
        return createConsumerFactory(kafkaProperties, sslBundles, LoginOtpEvent.class, "knowrau-notification-login-otp");
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, LoginOtpEvent>
    loginOtpKafkaListenerContainerFactory(ConsumerFactory<String, LoginOtpEvent> loginOtpConsumerFactory, DefaultErrorHandler kafkaErrorHandler) {

        ConcurrentKafkaListenerContainerFactory<String, LoginOtpEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(loginOtpConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);

        return factory;
    }
}