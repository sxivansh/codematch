package com.example.codematch.matching;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.codematch.common.Events;

import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "codematch.events", havingValue = "kafka")
class KafkaInbox {

    private final Matcher matcher;
    private final JsonMapper json;

    KafkaInbox(Matcher matcher, JsonMapper json) {
        this.matcher = matcher;
        this.json = json;
    }

    @KafkaListener(topics = Events.USER_REGISTERED, groupId = "matching")
    void registered(String message) {
        matcher.onRegistered(json.readValue(message, Events.UserRegistered.class));
    }

    @KafkaListener(topics = Events.SWIPE_CREATED, groupId = "matching")
    void swiped(String message) {
        matcher.onSwipe(json.readValue(message, Events.SwipeCreated.class));
    }
}
