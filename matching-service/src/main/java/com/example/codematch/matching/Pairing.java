package com.example.codematch.matching;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** A match. userA is always the smaller id, so a pair can only be stored once. */
@Entity
@Table(name = "matches", uniqueConstraints = @UniqueConstraint(columnNames = { "user_a", "user_b" }))
class Pairing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "user_a")
    long userA;
    @Column(name = "user_b")
    long userB;
    Instant createdAt = Instant.now();

    protected Pairing() {
    }

    Pairing(long first, long second) {
        this.userA = Math.min(first, second);
        this.userB = Math.max(first, second);
    }
}
