package com.example.codematch.common;

public interface EventPublisher {
    void publish(String topic, String key, Object event);
}
