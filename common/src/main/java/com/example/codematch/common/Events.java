package com.example.codematch.common;

import java.util.List;

/** Events that travel between services. */
public final class Events {
    public static final String USER_REGISTERED = "user.registered";
    public static final String SWIPE_CREATED = "swipe.created";
    public static final String MATCH_CREATED = "match.created";

    private Events() {
    }

    /** likedBy holds the sample profiles that already like a new user, so a demo can produce matches. */
    public record UserRegistered(long userId, List<Long> likedBy) {
    }

    public record SwipeCreated(long fromId, long toId, boolean like) {
        /** Same key for both directions of a pair, so Kafka processes them in order. */
        public String key() {
            return Math.min(fromId, toId) + "-" + Math.max(fromId, toId);
        }
    }

    public record MatchCreated(long userA, long userB) {
    }
}
