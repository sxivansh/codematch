package com.example.codematch.user;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.example.codematch.common.Events;

/**
 * Emails people who asked for it when they get a match. Uses Brevo's HTTPS API, because free hosting
 * usually blocks the SMTP ports. Lives in user-service, the only service that knows email addresses.
 */
@Component
class MatchMailer {

    private static final Logger log = LoggerFactory.getLogger(MatchMailer.class);

    private final AccountRepository accounts;
    private final Visibility visibility;
    private final String apiKey;
    private final String from;
    private final String appUrl;
    private final RestClient mail;

    MatchMailer(AccountRepository accounts, Visibility visibility,
            @Value("${codematch.mail.api-key:}") String apiKey,
            @Value("${codematch.mail.from:}") String from,
            @Value("${codematch.app-url:}") String appUrl,
            @Value("${codematch.mail.api-url:https://api.brevo.com}") String apiUrl) {
        this.accounts = accounts;
        this.visibility = visibility;
        this.apiKey = apiKey;
        this.from = from;
        this.appUrl = appUrl;
        this.mail = RestClient.builder().baseUrl(apiUrl).build();
    }

    @EventListener
    public void onMatch(Events.MatchCreated event) {
        if (apiKey.isBlank() || from.isBlank()) {
            return;
        }
        notifyOne(event.userA(), event.userB());
        notifyOne(event.userB(), event.userA());
    }

    private void notifyOne(long userId, long otherId) {
        Account to = accounts.findById(userId).orElse(null);
        Account other = accounts.findById(otherId).orElse(null);
        if (to == null || other == null || !to.emailOptIn || to.email == null
                || !visibility.canSee(to, other, visibility.hiddenFrom(userId))) {
            return;
        }
        String text = "You matched with " + other.displayName + " on CodeMatch.\n\n"
                + "Open " + appUrl + " to see their profile and links.\n\n"
                + "You get this because you turned on match emails. You can turn them off in your profile.";
        Map<String, Object> body = Map.of("sender", Map.of("email", from, "name", "CodeMatch"),
                "to", List.of(Map.of("email", to.email)),
                "subject", "You have a new match on CodeMatch",
                "textContent", text);
        CompletableFuture.runAsync(() -> {
            try {
                mail.post().uri("/v3/smtp/email").header("api-key", apiKey).body(body).retrieve().toBodilessEntity();
            } catch (RuntimeException failed) {
                log.warn("Match email for account {} was not sent: {}", userId, failed.getClass().getSimpleName());
            }
        });
    }
}
