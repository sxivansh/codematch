package com.example.codematch.notification;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.example.codematch.common.Events;

@Service
class Notifier {

    private final NotificationRepository notifications;

    Notifier(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @EventListener
    public void onMatch(Events.MatchCreated event) {
        add(event.userA(), event.userB());
        add(event.userB(), event.userA());
    }

    private void add(long userId, long otherId) {
        if (!notifications.existsByUserIdAndOtherId(userId, otherId)) {
            notifications.save(new Notification(userId, otherId));
        }
    }
}
