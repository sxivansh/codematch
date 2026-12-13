package com.example.codematch.user;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.codematch.common.Events;

import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "codematch.events", havingValue = "kafka")
class MailInbox {

    private final MatchMailer mailer;
    private final JsonMapper json;

    MailInbox(MatchMailer mailer, JsonMapper json) {
        this.mailer = mailer;
        this.json = json;
    }

    @KafkaListener(topics = Events.MATCH_CREATED, groupId = "mailer")
    void matched(String message) {
        mailer.onMatch(json.readValue(message, Events.MatchCreated.class));
    }
}
