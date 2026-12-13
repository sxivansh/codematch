package com.example.codematch.user;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import com.example.codematch.common.EventPublisher;
import com.example.codematch.common.Events;

/** What both ways of signing in share. */
@Component
class Accounts {

    private final AccountRepository accounts;
    private final JwtEncoder jwt;
    private final EventPublisher events;

    Accounts(AccountRepository accounts, JwtEncoder jwt, EventPublisher events) {
        this.accounts = accounts;
        this.jwt = jwt;
        this.events = events;
    }

    /** Every other sample profile already likes a newcomer, so the demo can show a match. */
    void announce(Account account) {
        List<Account> samples = accounts.findBySampleTrueOrderById();
        List<Long> likedBy = IntStream.range(0, samples.size())
                .filter(i -> i % 2 == 0).mapToObj(i -> samples.get(i).id).toList();
        events.publish(Events.USER_REGISTERED, String.valueOf(account.id),
                new Events.UserRegistered(account.id, likedBy));
    }

    String token(long accountId) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(String.valueOf(accountId))
                .issuedAt(now).expiresAt(now.plus(Duration.ofHours(2))).build();
        return jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
