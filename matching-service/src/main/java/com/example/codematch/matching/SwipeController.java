package com.example.codematch.matching;

import java.time.Instant;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.codematch.common.EventPublisher;
import com.example.codematch.common.Events;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api")
class SwipeController {

    record SwipeRequest(@NotNull @Positive Long toId, @NotNull Boolean like) {
    }

    record Accepted(String event) {
    }

    record Match(long userId, Instant at) {
    }

    private final SwipeRepository swipes;
    private final PairingRepository pairings;
    private final EventPublisher events;

    SwipeController(SwipeRepository swipes, PairingRepository pairings, EventPublisher events) {
        this.swipes = swipes;
        this.pairings = pairings;
        this.events = events;
    }

    @PostMapping("/swipes")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Accepted swipe(@AuthenticationPrincipal Jwt token, @Valid @RequestBody SwipeRequest in) {
        long me = Long.parseLong(token.getSubject()); // never trust a sender id from the request body
        if (me == in.toId()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot swipe on yourself");
        }
        try {
            swipes.saveAndFlush(new Swipe(me, in.toId(), in.like()));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already swiped");
        }
        var event = new Events.SwipeCreated(me, in.toId(), in.like());
        events.publish(Events.SWIPE_CREATED, event.key(), event);
        return new Accepted(Events.SWIPE_CREATED);
    }

    @GetMapping("/swipes")
    List<Long> swiped(@AuthenticationPrincipal Jwt token) {
        return swipes.findByFromId(Long.parseLong(token.getSubject())).stream().map(s -> s.toId).toList();
    }

    @GetMapping("/matches")
    List<Match> matches(@AuthenticationPrincipal Jwt token) {
        long me = Long.parseLong(token.getSubject());
        return pairings.findByUserAOrUserBOrderByIdDesc(me, me).stream()
                .map(p -> new Match(p.userA == me ? p.userB : p.userA, p.createdAt)).toList();
    }
}
