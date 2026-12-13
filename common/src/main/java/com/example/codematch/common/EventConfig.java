package com.example.codematch.common;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

import tools.jackson.databind.json.JsonMapper;

/**
 * codematch.events=kafka : events go through Kafka (the microservices setup).
 * codematch.events=local : events stay inside one JVM (the single-app demo).
 */
@Configuration
public class EventConfig {

    @Bean
    @ConditionalOnProperty(name = "codematch.events", havingValue = "kafka")
    EventPublisher kafkaPublisher(KafkaTemplate<String, String> kafka, JsonMapper json) {
        return (topic, key, event) -> kafka.send(topic, key, json.writeValueAsString(event));
    }

    @Bean
    @ConditionalOnProperty(name = "codematch.events", havingValue = "local", matchIfMissing = true)
    EventPublisher localPublisher(ApplicationEventPublisher publisher) {
        return (topic, key, event) -> publisher.publishEvent(event);
    }
}
