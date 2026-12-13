package com.example.codematch.notification;

import java.time.Instant;
import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NotificationController {

    record Item(long otherId, Instant at) {
    }

    private final NotificationRepository notifications;

    NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/api/notifications")
    List<Item> mine(@AuthenticationPrincipal Jwt token) {
        return notifications.findTop20ByUserIdOrderByIdDesc(Long.parseLong(token.getSubject())).stream()
                .map(n -> new Item(n.otherId, n.createdAt)).toList();
    }
}
