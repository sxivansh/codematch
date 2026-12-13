package com.example.codematch.matching;

import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.example.codematch.common.EventPublisher;
import com.example.codematch.common.Events;

/** Reacts to events. In Kafka mode KafkaInbox calls these methods; in local mode Spring does. */
@Service
class Matcher {

    private final SwipeRepository swipes;
    private final PairingRepository pairings;
    private final EventPublisher events;

    Matcher(SwipeRepository swipes, PairingRepository pairings, EventPublisher events) {
        this.swipes = swipes;
        this.pairings = pairings;
        this.events = events;
    }

    @EventListener
    public void onRegistered(Events.UserRegistered event) {
        for (long liker : event.likedBy()) {
            if (!swipes.existsByFromIdAndToId(liker, event.userId())) {
                swipes.save(new Swipe(liker, event.userId(), true));
            }
        }
    }

    @EventListener
    public void onSwipe(Events.SwipeCreated event) {
        if (!event.like() || !swipes.existsByFromIdAndToIdAndLikedTrue(event.toId(), event.fromId())) {
            return;
        }
        Pairing pairing = new Pairing(event.fromId(), event.toId());
        if (pairings.existsByUserAAndUserB(pairing.userA, pairing.userB)) {
            return;
        }
        try {
            pairings.saveAndFlush(pairing);
        } catch (DataIntegrityViolationException alreadyMatched) {
            return;
        }
        events.publish(Events.MATCH_CREATED, event.key(), new Events.MatchCreated(pairing.userA, pairing.userB));
    }
}
