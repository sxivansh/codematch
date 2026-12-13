package com.example.codematch.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.codematch.common.Events;

import tools.jackson.databind.json.JsonMapper;

@Component("notificationInbox")
@ConditionalOnProperty(name = "codematch.events", havingValue = "kafka")
class KafkaInbox {

    private final Notifier notifier;
    private final JsonMapper json;

    KafkaInbox(Notifier notifier, JsonMapper json) {
        this.notifier = notifier;
        this.json = json;
    }

    @KafkaListener(topics = Events.MATCH_CREATED, groupId = "notification")
    void matched(String message) {
        notifier.onMatch(json.readValue(message, Events.MatchCreated.class));
    }
}
