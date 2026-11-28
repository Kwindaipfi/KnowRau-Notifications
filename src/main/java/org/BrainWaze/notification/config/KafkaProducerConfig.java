package org.BrainWaze.notification.config;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class KafkaProducerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<Object, Object> producerFactory() {

        Map<String, Object> properties = new HashMap<>();

        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        properties.put(ProducerConfig.ACKS_CONFIG, "all");
        properties.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        properties.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);
        properties.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

        // Key serializers
        Map<Class<?>, Serializer<?>> keySerializers =
                new LinkedHashMap<>();

        keySerializers.put(
                String.class,
                new StringSerializer()
        );

        keySerializers.put(
                byte[].class,
                new ByteArraySerializer()
        );

        // Value serializers
        Map<Class<?>, Serializer<?>> valueSerializers =
                new LinkedHashMap<>();

        valueSerializers.put(
                byte[].class,
                new ByteArraySerializer()
        );

        valueSerializers.put(
                Object.class,
                new JsonSerializer<>()
        );

        DelegatingByTypeSerializer keySerializer =
                new DelegatingByTypeSerializer(
                        keySerializers,
                        true
                );

        DelegatingByTypeSerializer valueSerializer =
                new DelegatingByTypeSerializer(
                        valueSerializers,
                        true
                );

        return new DefaultKafkaProducerFactory<>(
                properties,
                keySerializer,
                valueSerializer
        );
    }

    @Bean
    public KafkaTemplate<Object, Object> kafkaTemplate(
            ProducerFactory<Object, Object> producerFactory
    ) {

        return new KafkaTemplate<>(producerFactory);
    }
}