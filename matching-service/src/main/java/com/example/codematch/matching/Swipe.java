package com.example.codematch.matching;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "swipes", uniqueConstraints = @UniqueConstraint(columnNames = { "from_id", "to_id" }))
class Swipe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @jakarta.persistence.Column(name = "from_id")
    long fromId;
    @jakarta.persistence.Column(name = "to_id")
    long toId;
    boolean liked;

    protected Swipe() {
    }

    Swipe(long fromId, long toId, boolean liked) {
        this.fromId = fromId;
        this.toId = toId;
        this.liked = liked;
    }
}
